package com.codeair.mhe.browser

import java.net.IDN
import java.net.URI
import java.security.SecureRandom

/**
 * Pure vault rules shared by the app UI and (for the eval block list) the
 * guest pocket-browser CLI. Nothing in here stores or logs a password;
 * scripts built here are evaluated in the page by the app itself and only
 * ever return booleans/counts, never field values.
 */

/** Exact host for a vault entry, from a bare host or a full URL. */
fun normalizeVaultDomain(input: String?): String? {
    val raw = input?.trim().orEmpty()
    if (raw.isBlank() || raw.any { it.isWhitespace() }) return null
    val host = if (raw.contains("://")) {
        runCatching { URI(raw).host }.getOrNull()
    } else {
        // Bare host, optionally with a port or path the user pasted.
        raw.substringBefore('/').substringBefore(':')
    }?.trim()?.lowercase()?.removeSuffix(".") ?: return null
    if (host.isBlank() || host.contains('_')) return null
    val ascii = runCatching { IDN.toASCII(host) }.getOrNull()?.lowercase() ?: return null
    if (ascii == "localhost") return ascii
    val labels = ascii.split('.')
    if (labels.size < 2) return null
    if (labels.any { it.isBlank() || it.startsWith("-") || it.endsWith("-") }) return null
    if (labels.last().length < 2 || labels.last().all { it.isDigit() }) return null
    return ascii
}

/**
 * Domain a page URL may autofill for. HTTPS only, except loopback dev
 * servers. Subdomains never match a parent entry and vice versa: the
 * returned host must equal the entry domain exactly.
 */
fun vaultDomainForUrl(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    val host = uri.host?.lowercase()?.removeSuffix(".") ?: return null
    val loopback = host == "localhost" || host == "127.0.0.1" || host == "::1"
    if (scheme != "https" && !(scheme == "http" && loopback)) return null
    if (loopback) return host
    return normalizeVaultDomain(host)
}

fun vaultMatchesUrl(entryDomain: String, url: String?): Boolean =
    normalizeVaultDomain(entryDomain) != null &&
        normalizeVaultDomain(entryDomain) == vaultDomainForUrl(url)

private const val VAULT_PW_LOWER = "abcdefghjkmnpqrstuvwxyz"
private const val VAULT_PW_UPPER = "ABCDEFGHJKMNPQRSTUVWXYZ"
private const val VAULT_PW_DIGITS = "23456789"
private const val VAULT_PW_SYMBOLS = "!@#\$%^&*()-_=+"
const val VAULT_GENERATED_LENGTH = 20

/** Strong signup password: every class present, SecureRandom throughout. */
fun generateVaultPassword(random: SecureRandom = SecureRandom(), length: Int = VAULT_GENERATED_LENGTH): String {
    require(length >= 12) { "Generated password too short" }
    val classes = listOf(VAULT_PW_LOWER, VAULT_PW_UPPER, VAULT_PW_DIGITS, VAULT_PW_SYMBOLS)
    val all = classes.joinToString("")
    val chars = MutableList(length) { all[random.nextInt(all.length)] }
    // Guarantee one of each class, then shuffle so positions leak nothing.
    classes.forEachIndexed { index, pool -> chars[index] = pool[random.nextInt(pool.length)] }
    for (i in chars.lastIndex downTo 1) {
        val j = random.nextInt(i + 1)
        val tmp = chars[i]; chars[i] = chars[j]; chars[j] = tmp
    }
    return chars.joinToString("")
}

data class VaultFormProbe(
    val hasPassword: Boolean,
    val passwordCount: Int,
    val hasNewPassword: Boolean,
    val hasUsername: Boolean,
    val passwordFilled: Boolean,
)

/** Booleans only. The probe never reads a field value back to the app. */
fun buildFormProbeScript(): String = """
(function(){
  var pw=[].slice.call(document.querySelectorAll('input[type="password"]'));
  var visible=pw.filter(function(e){return e.offsetParent!==null||e.getClientRects().length>0;});
  var fields=visible.length?visible:pw;
  var user=document.querySelector('input[autocomplete="username"],input[autocomplete="email"],input[type="email"]');
  return JSON.stringify({
    hasPassword: fields.length>0,
    passwordCount: fields.length,
    hasNewPassword: fields.some(function(e){return (e.getAttribute('autocomplete')||'').indexOf('new-password')>=0;}),
    hasUsername: !!user,
    passwordFilled: fields.some(function(e){return e.value.length>0;})
  });
})()
""".trimIndent()

/** evaluateJavascript hands back a JSON-quoted string; unwrap then parse. */
fun parseFormProbe(result: String?): VaultFormProbe? {
    val json = unquoteJsResult(result) ?: return null
    if (!json.contains("\"hasPassword\"")) return null
    fun bool(field: String) = json.contains("\"$field\":true")
    val count = Regex("\"passwordCount\"\\s*:\\s*(\\d+)").find(json)
        ?.groupValues?.get(1)?.toIntOrNull() ?: 0
    return VaultFormProbe(
        hasPassword = bool("hasPassword"),
        passwordCount = count,
        hasNewPassword = bool("hasNewPassword"),
        hasUsername = bool("hasUsername"),
        passwordFilled = bool("passwordFilled"),
    )
}

fun unquoteJsResult(result: String?): String? {
    val raw = result?.trim().orEmpty()
    if (raw.isBlank() || raw == "null" || raw == "undefined") return null
    if (!raw.startsWith("\"")) return raw
    return readJsonString(raw, 0)
}

private fun jsSetValueHelper(): String = """
  function setVal(el,v){
    var proto=Object.getPrototypeOf(el);
    var desc=Object.getOwnPropertyDescriptor(proto,'value')||
      Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value');
    if(desc&&desc.set){desc.set.call(el,v);}else{el.value=v;}
    el.dispatchEvent(new Event('input',{bubbles:true}));
    el.dispatchEvent(new Event('change',{bubbles:true}));
  }
  function mark(el){el.setAttribute('data-conzyx-vault','1');el.type='password';}
""".trimIndent()

/**
 * Fill the login form. Returns only {"filled":bool,"fields":n}; the
 * password exists inside this script string and the page field, nowhere
 * else, and is never echoed back.
 */
fun buildAutofillScript(username: String, password: String): String = """
(function(){
${jsSetValueHelper()}
  var pw=[].slice.call(document.querySelectorAll('input[type="password"]'));
  if(!pw.length){return JSON.stringify({filled:false,fields:0});}
  var user=document.querySelector('input[autocomplete="username"],input[autocomplete="email"],input[type="email"],input[type="text"],input[type="tel"]');
  var fields=0;
  if(user){setVal(user,${jsonEscape(username)});fields++;}
  mark(pw[0]);setVal(pw[0],${jsonEscape(password)});fields++;
  return JSON.stringify({filled:true,fields:fields});
})()
""".trimIndent()

/** Fill password + confirm on a signup form with a generated password. */
fun buildGenerateFillScript(password: String): String = """
(function(){
${jsSetValueHelper()}
  var pw=[].slice.call(document.querySelectorAll('input[type="password"]'));
  if(!pw.length){return JSON.stringify({filled:false,fields:0});}
  pw.forEach(function(el){mark(el);setVal(el,${jsonEscape(password)});});
  return JSON.stringify({filled:true,fields:pw.length});
})()
""".trimIndent()

/** Username only, for saving a generated signup login after user says yes. */
fun buildReadUsernameScript(): String = """
(function(){
  var user=document.querySelector('input[autocomplete="username"],input[autocomplete="email"],input[type="email"],input[type="text"],input[type="tel"]');
  return JSON.stringify({username:user?user.value:''});
})()
""".trimIndent()

/**
 * Read back a login the user typed themselves. Only ever run after the
 * user taps Save; the result goes straight into the encrypted vault and
 * is never logged or shown.
 */
fun buildReadCredentialsScript(): String = """
(function(){
  var pw=document.querySelector('input[type="password"]');
  var user=document.querySelector('input[autocomplete="username"],input[autocomplete="email"],input[type="email"],input[type="text"],input[type="tel"]');
  return JSON.stringify({username:user?user.value:'',password:pw?pw.value:''});
})()
""".trimIndent()

fun parseReadCredentials(result: String?): Pair<String, String>? {
    val json = unquoteJsResult(result) ?: return null
    val username = parseStringField(json, "username")
    val password = parseStringField(json, "password")
    if (password.isBlank()) return null
    return username to password
}

fun parseReadUsername(result: String?): String {
    val json = unquoteJsResult(result) ?: return ""
    return parseStringField(json, "username")
}

/**
 * Re-mask before any screenshot: a site show-password toggle must not put
 * a vault password into a capture. Vault-marked fields are forced back
 * to type=password and focus is dropped.
 */
fun buildMaskScript(): String = """
(function(){
  var marked=document.querySelectorAll('[data-conzyx-vault]');
  marked.forEach(function(el){el.type='password';});
  if(document.activeElement&&document.activeElement.blur){document.activeElement.blur();}
  return JSON.stringify({masked:marked.length});
})()
""".trimIndent()

/**
 * Agent eval guard, shared verbatim with the guest CLI. Defense in depth
 * only: the real boundary is that autofill pauses agent control first,
 * because a CDP-attached agent could otherwise read the DOM directly.
 */
val VAULT_EVAL_BLOCK_PATTERNS: List<String> = listOf(
    "password",
    "conzyx-vault",
    "current-password",
    "new-password",
)

fun isBlockedAgentEval(code: String): Boolean {
    val lower = code.lowercase()
    return VAULT_EVAL_BLOCK_PATTERNS.any { lower.contains(it) }
}
