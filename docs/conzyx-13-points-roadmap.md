# Conzyx 13 Points Roadmap (14 Dec 2026)

Order: user order 14 Dec 11:10 IST. Har phase: code -> unit tests -> commit -> push -> CI green. Koi extra screen/option nahi.

## Part A pehle: Agent setup only
- Agents menu me Builder/Tester/Reviewer role list hatao. Sirf asli agents: Your API, Antigravity, Claude Code, Codex, DeepSeek Harness.
- Agent par click = seedha Agent setup screen. Detail/run/team/builder section nahi.
- Agent menu (three-dot) me bhi builder/team/add-role nahi.

## Phase 1
1. Backup & Restore encrypted: Settings > General me ek row. Projects+chats+settings ek file, password ho to AES-256-GCM (PBKDF2), API keys/logins sirf password wale backup me. Restore purana delete nahi karta, copy banata hai. Onboarding pehli screen par Restore.
2. What's New: update ke baad pehli baar khulne par ek baar screen, phir kabhi nahi us version ke liye.
3. Hindi language: Settings Language me English/Hindi, values-hi strings, app locale sach me badle.

## Phase 2
6. Terminal Stop + prompt: Stop button pehle se hai, project chhodte time running terminal ho to "stop karu ya chalne du" poochho.
7. Chat auto-scroll pause: upar scroll karte hi auto-scroll ruke, neeche aate hi wapas.
10. Connection test: provider save se pehle Test, galat key wahi pakdi jaye (setup card me maujood, verify + gap band).
11. Skip AI setup: onboarding me "Baad me karunga", seedha app me entry, setup baad me Agent setup se.

## Phase 3
4. Custom headers + WebSearch: provider form me custom headers field, headers har API call me jayein; chat me WebSearch toggle, on ho to agent ko web search tool/instruction mile.
5. Files syntax + Git commit/push: file editor me syntax highlighting (maujood, verify), Files/Git dialog se commit/push (maujood, verify), gap ho to band.
12. Agent update progress: percentage + MB + speed live Agent setup me.

## Phase 4
8. Runtime self-repair: startup par toota runtime, projects bachakar repair, fail ho to rollback/old state safe.
9. Toolchain remove: Settings runtime me Python/Android/C++/PHP alag se remove, projects safe (maujood removeDevStack, verify har stack).
13. v1+v2+v3 signatures: release signing config me teeno explicit on.

## Ant
Version bump 3.5.28 (92), release-ready report. Play/GitHub release parent ke order par.
