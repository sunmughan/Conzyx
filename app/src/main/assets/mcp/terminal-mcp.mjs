// Terminal MCP — first-party MCP stdio server for Conzyx (§8.4).
//
// There is no official @modelcontextprotocol terminal server, so Conzyx
// ships this small script as an app asset. The app copies it into the
// active project's `.agents/mcp/` at install/start time and runs it with
// `node` inside the Conzyx guest runtime, with cwd bound to the project
// workspace, so `run_command` runs shell commands in the project.
//
// Protocol: newline-delimited JSON-RPC 2.0 over stdio (the MCP stdio
// transport). One tool only: `run_command` runs `bash -lc <command>`.
// Output is capped at 64 KB; a command that exceeds its timeout is
// killed and reported as an error. The tool never runs anything by
// itself: every call still passes the app's MCP permission prompt gate,
// because a shell command can change files.
import { spawn } from 'node:child_process';

const MAX_OUTPUT_BYTES = 64 * 1024;
const DEFAULT_TIMEOUT_MS = 30_000;
const MAX_TIMEOUT_MS = 120_000;

function send(obj) {
  process.stdout.write(JSON.stringify(obj) + '\n');
}

function result(id, value) {
  send({ jsonrpc: '2.0', id, result: value });
}

function error(id, code, message) {
  send({ jsonrpc: '2.0', id, error: { code, message } });
}

function runCommand(command, timeoutMs) {
  return new Promise((resolve) => {
    const child = spawn('bash', ['-lc', command], { cwd: process.cwd() });
    let output = '';
    let killed = false;
    const timer = setTimeout(() => {
      killed = true;
      child.kill('SIGKILL');
    }, timeoutMs);
    const append = (chunk) => {
      if (output.length >= MAX_OUTPUT_BYTES) return;
      output += chunk.toString('utf8').slice(0, MAX_OUTPUT_BYTES - output.length);
    };
    child.stdout.on('data', append);
    child.stderr.on('data', append);
    child.on('error', (err) => {
      clearTimeout(timer);
      resolve({ exitCode: -1, output: `failed to start shell: ${err.message}\n`, timedOut: false });
    });
    child.on('close', (code) => {
      clearTimeout(timer);
      if (killed) {
        resolve({ exitCode: -1, output: output + `\n[command timed out after ${timeoutMs}ms and was killed]`, timedOut: true });
      } else {
        resolve({ exitCode: code === null ? -1 : code, output, timedOut: false });
      }
    });
  });
}

async function handleCall(id, params) {
  if (!params || params.name !== 'run_command') {
    error(id, -32602, `unknown tool: ${params && params.name}`);
    return;
  }
  const args = params.arguments || {};
  if (typeof args.command !== 'string' || args.command.trim() === '') {
    error(id, -32602, 'run_command requires a non-empty "command" string');
    return;
  }
  const timeoutMs = Math.min(
    Math.max(1, Number(args.timeout_ms) || DEFAULT_TIMEOUT_MS),
    MAX_TIMEOUT_MS,
  );
  const { exitCode, output, timedOut } = await runCommand(args.command, timeoutMs);
  result(id, {
    content: [{ type: 'text', text: `exit code: ${exitCode}\n${output}` }],
    isError: exitCode !== 0 || timedOut,
  });
}

function handleMessage(msg) {
  if (!msg || typeof msg !== 'object' || msg.jsonrpc !== '2.0') return;
  // Notifications (no id) need no reply.
  if (msg.id === undefined || msg.id === null) return;
  const { id, method, params } = msg;
  switch (method) {
    case 'initialize':
      result(id, {
        protocolVersion: '2024-11-05',
        capabilities: { tools: {} },
        serverInfo: { name: 'terminal-mcp', version: '1.0.0' },
      });
      break;
    case 'tools/list':
      result(id, {
        tools: [{
          name: 'run_command',
          description: 'Run a shell command in the project directory and return its output.',
          inputSchema: {
            type: 'object',
            properties: {
              command: { type: 'string', description: 'Shell command to run (bash -lc).' },
              timeout_ms: { type: 'number', description: 'Timeout in milliseconds (default 30000, max 120000).' },
            },
            required: ['command'],
          },
        }],
      });
      break;
    case 'tools/call':
      handleCall(id, params).catch((err) => error(id, -32603, String(err && err.message || err)));
      break;
    case 'ping':
      result(id, {});
      break;
    default:
      error(id, -32601, `method not found: ${method}`);
  }
}

let buffer = '';
process.stdin.setEncoding('utf8');
process.stdin.on('data', (chunk) => {
  buffer += chunk;
  let index;
  while ((index = buffer.indexOf('\n')) >= 0) {
    const line = buffer.slice(0, index).trim();
    buffer = buffer.slice(index + 1);
    if (line === '') continue;
    try {
      handleMessage(JSON.parse(line));
    } catch (err) {
      process.stderr.write(`terminal-mcp: bad JSON: ${err.message}\n`);
    }
  }
});
