package com.codeair.mhe.runtime

/**
 * Meta Automation inside Conzyx: the config the dialog collects, the
 * one-question-at-a-time wizard model, and the pure builders that turn the
 * answers into the files the guest meta-automation clone consumes.
 *
 * Everything in this file is pure Kotlin (no Android, no guest), so it is
 * unit tested without a device. The answers JSON shape matches what the
 * upstream scripts expect: threads-agent.js onboard --answers <json>
 * (flat identity/profile/company keys, nested behavior/browser/safety) and
 * scripts/setup-job-engine.js --answers <json> (flat keys).
 */

enum class MetaAutomationMode { SOCIAL, JOB }

enum class MetaQuestionKind { TEXT, CHOICE, TOGGLE, NUMBER }

data class MetaQuestion(
    val key: String,
    val section: String,
    val title: String,
    val hint: String = "",
    val kind: MetaQuestionKind = MetaQuestionKind.TEXT,
    val choices: List<String> = emptyList(),
)

data class MetaAutomationConfig(
    val autopilotMode: MetaAutomationMode = MetaAutomationMode.SOCIAL,
    val founderName: String = "Sunmughan Swamy",
    val founderRole: String = "Founder and CTO",
    val bio: String = "Founder and CTO of Codeair Software Solutions.",
    val expertise: String = "Web apps, mobile apps, AI automation",
    val location: String = "Durg, Chhattisgarh",
    val timezone: String = "Asia/Kolkata",
    val languages: String = "English, Hindi",
    val founderProfile: String = "",
    val threadsUsername: String = "sunmughan",
    val github: String = "https://github.com/sunmughan",
    val personalWebsite: String = "https://codeair.tech",
    val founderWhatsApp: String = "",
    val companyName: String = "Codeair Software Solutions",
    val companyWebsite: String = "https://codeair.tech",
    val companySummary: String = "Custom software, SaaS, web apps, mobile apps and AI workflows.",
    val companyProduct: String = "",
    val audience: String = "Small businesses that need a website or AI automation",
    val approvedServices: String = "Custom Software, SaaS, Web Apps, Mobile Apps, AI Workflows",
    val excludedServices: String = "Graphic Design, SEO, Accounting, Recruitment",
    val voice: String = "Professional, human, concise, helpful",
    val objective: String = "Build genuine business relationships and discover relevant opportunities",
    val cta: String = "",
    val forbidden: String = "",
    val autoLike: Boolean = false,
    val autoComment: Boolean = false,
    val autoReply: Boolean = false,
    val autoDm: Boolean = false,
    val autoFollow: Boolean = false,
    val autoConnect: Boolean = false,
    val autoPublish: Boolean = false,
    val platforms: String = "threads, facebook, linkedin",
    val executionMode: String = "round-robin",
    val dryRun: Boolean = true,
    val approval: Boolean = true,
    val likes: Int = 30,
    val comments: Int = 5,
    val replies: Int = 5,
    val dms: Int = 5,
    val follows: Int = 10,
    val connects: Int = 10,
    val publishes: Int = 2,
    val scanSeconds: Int = 300,
    val aiProvider: String = "antigravity",
    val aiModel: String = "",
    val antigravityModel: String = "",
    val openaiApiKey: String = "",
    val openaiBaseUrl: String = "",
    val goLive: Boolean = false,
    val googleAccountEmail: String = "sunmughan@gmail.com",
    val baseResumePath: String = "",
    val applicationMode: String = "manual",
    val minMatchScore: Int = 70,
    val maxApplicationsPerDay: Int = 5,
    val hasPortfolio: String = "y",
    val portfolioUrl: String = "https://github.com/sunmughan",
    val portfolioConsent: String = "manual",
) {
    /** Current value of one wizard question, as the dialog shows it. */
    fun valueOf(key: String): String = when (key) {
        "autopilotMode" -> if (autopilotMode == MetaAutomationMode.JOB) "job" else "social"
        "founderName" -> founderName
        "founderRole" -> founderRole
        "bio" -> bio
        "expertise" -> expertise
        "location" -> location
        "timezone" -> timezone
        "languages" -> languages
        "founderProfile" -> founderProfile
        "threadsUsername" -> threadsUsername
        "github" -> github
        "personalWebsite" -> personalWebsite
        "founderWhatsApp" -> founderWhatsApp
        "companyName" -> companyName
        "companyWebsite" -> companyWebsite
        "companySummary" -> companySummary
        "companyProduct" -> companyProduct
        "audience" -> audience
        "approvedServices" -> approvedServices
        "excludedServices" -> excludedServices
        "voice" -> voice
        "objective" -> objective
        "cta" -> cta
        "forbidden" -> forbidden
        "autoLike" -> autoLike.toString()
        "autoComment" -> autoComment.toString()
        "autoReply" -> autoReply.toString()
        "autoDm" -> autoDm.toString()
        "autoFollow" -> autoFollow.toString()
        "autoConnect" -> autoConnect.toString()
        "autoPublish" -> autoPublish.toString()
        "platforms" -> platforms
        "executionMode" -> executionMode
        "dryRun" -> dryRun.toString()
        "approval" -> approval.toString()
        "likes" -> likes.toString()
        "comments" -> comments.toString()
        "replies" -> replies.toString()
        "dms" -> dms.toString()
        "follows" -> follows.toString()
        "connects" -> connects.toString()
        "publishes" -> publishes.toString()
        "scanSeconds" -> scanSeconds.toString()
        "aiProvider" -> aiProvider
        "aiModel" -> aiModel
        "antigravityModel" -> antigravityModel
        "openaiApiKey" -> openaiApiKey
        "openaiBaseUrl" -> openaiBaseUrl
        "goLive" -> goLive.toString()
        "googleAccountEmail" -> googleAccountEmail
        "baseResumePath" -> baseResumePath
        "applicationMode" -> applicationMode
        "minMatchScore" -> minMatchScore.toString()
        "maxApplicationsPerDay" -> maxApplicationsPerDay.toString()
        "hasPortfolio" -> hasPortfolio
        "portfolioUrl" -> portfolioUrl
        "portfolioConsent" -> portfolioConsent
        else -> ""
    }

    /** Returns a copy with one wizard answer applied. Unknown keys no-op. */
    fun withAnswer(key: String, value: String): MetaAutomationConfig {
        val text = value.trim()
        return when (key) {
            "autopilotMode" -> copy(autopilotMode = if (text == "job") MetaAutomationMode.JOB else MetaAutomationMode.SOCIAL)
            "founderName" -> copy(founderName = text)
            "founderRole" -> copy(founderRole = text)
            "bio" -> copy(bio = text)
            "expertise" -> copy(expertise = text)
            "location" -> copy(location = text)
            "timezone" -> copy(timezone = text)
            "languages" -> copy(languages = text)
            "founderProfile" -> copy(founderProfile = text)
            "threadsUsername" -> copy(threadsUsername = text)
            "github" -> copy(github = text)
            "personalWebsite" -> copy(personalWebsite = text)
            "founderWhatsApp" -> copy(founderWhatsApp = text)
            "companyName" -> copy(companyName = text)
            "companyWebsite" -> copy(companyWebsite = text)
            "companySummary" -> copy(companySummary = text)
            "companyProduct" -> copy(companyProduct = text)
            "audience" -> copy(audience = text)
            "approvedServices" -> copy(approvedServices = text)
            "excludedServices" -> copy(excludedServices = text)
            "voice" -> copy(voice = text)
            "objective" -> copy(objective = text)
            "cta" -> copy(cta = text)
            "forbidden" -> copy(forbidden = text)
            "autoLike" -> copy(autoLike = text == "true")
            "autoComment" -> copy(autoComment = text == "true")
            "autoReply" -> copy(autoReply = text == "true")
            "autoDm" -> copy(autoDm = text == "true")
            "autoFollow" -> copy(autoFollow = text == "true")
            "autoConnect" -> copy(autoConnect = text == "true")
            "autoPublish" -> copy(autoPublish = text == "true")
            "platforms" -> copy(platforms = text)
            "executionMode" -> copy(executionMode = text)
            "dryRun" -> copy(dryRun = text == "true")
            "approval" -> copy(approval = text == "true")
            "likes" -> copy(likes = text.toIntOrNull() ?: likes)
            "comments" -> copy(comments = text.toIntOrNull() ?: comments)
            "replies" -> copy(replies = text.toIntOrNull() ?: replies)
            "dms" -> copy(dms = text.toIntOrNull() ?: dms)
            "follows" -> copy(follows = text.toIntOrNull() ?: follows)
            "connects" -> copy(connects = text.toIntOrNull() ?: connects)
            "publishes" -> copy(publishes = text.toIntOrNull() ?: publishes)
            "scanSeconds" -> copy(scanSeconds = text.toIntOrNull() ?: scanSeconds)
            "aiProvider" -> copy(aiProvider = text)
            "aiModel" -> copy(aiModel = text)
            "antigravityModel" -> copy(antigravityModel = text)
            "openaiApiKey" -> copy(openaiApiKey = text)
            "openaiBaseUrl" -> copy(openaiBaseUrl = text)
            "goLive" -> copy(goLive = text == "true")
            "googleAccountEmail" -> copy(googleAccountEmail = text)
            "baseResumePath" -> copy(baseResumePath = text)
            "applicationMode" -> copy(applicationMode = text)
            "minMatchScore" -> copy(minMatchScore = text.toIntOrNull() ?: minMatchScore)
            "maxApplicationsPerDay" -> copy(maxApplicationsPerDay = text.toIntOrNull() ?: maxApplicationsPerDay)
            "hasPortfolio" -> copy(hasPortfolio = text)
            "portfolioUrl" -> copy(portfolioUrl = text)
            "portfolioConsent" -> copy(portfolioConsent = text)
            else -> this
        }
    }

    /**
     * The wizard, one question at a time, in the same order as the
     * upstream onboard sections (identity, profiles, company, behaviour,
     * browser, safety/AI) plus the job setup when Job mode is picked.
     * Browser type and CDP URL are never asked: they are always chromix
     * and the current project's bridge port. The go-live question is last.
     */
    fun questions(): List<MetaQuestion> {
        val list = mutableListOf(
            MetaQuestion("autopilotMode", "Mode", "What should run?", "Social posts and replies, or Freelancer job applications.", MetaQuestionKind.CHOICE, listOf("social", "job")),
            MetaQuestion("founderName", "Identity", "Full name"),
            MetaQuestion("founderRole", "Identity", "Role / title"),
            MetaQuestion("bio", "Identity", "Professional bio"),
            MetaQuestion("expertise", "Identity", "Skills / expertise", "Comma-separated"),
            MetaQuestion("location", "Identity", "Location"),
            MetaQuestion("timezone", "Identity", "Timezone"),
            MetaQuestion("languages", "Identity", "Languages", "Optional, comma-separated"),
            MetaQuestion("founderProfile", "Profiles", "LinkedIn URL"),
            MetaQuestion("threadsUsername", "Profiles", "Threads username", "Without @"),
            MetaQuestion("github", "Profiles", "GitHub URL"),
            MetaQuestion("personalWebsite", "Profiles", "Personal website", "Optional"),
            MetaQuestion("founderWhatsApp", "Profiles", "WhatsApp booking URL", "Optional"),
            MetaQuestion("companyName", "Company", "Company / brand name"),
            MetaQuestion("companyWebsite", "Company", "Company website"),
            MetaQuestion("companySummary", "Company", "What does the company do?"),
            MetaQuestion("companyProduct", "Company", "Main product / demo URL", "Optional"),
            MetaQuestion("audience", "Company", "Ideal customers / audience"),
            MetaQuestion("approvedServices", "Company", "Approved services", "Comma-separated"),
            MetaQuestion("excludedServices", "Company", "Do-not-sell services", "Comma-separated"),
            MetaQuestion("voice", "Behaviour", "Communication style"),
            MetaQuestion("objective", "Behaviour", "Primary objective"),
            MetaQuestion("cta", "Behaviour", "Preferred CTA", "Optional"),
            MetaQuestion("forbidden", "Behaviour", "Topics / claims to avoid", "Optional"),
            MetaQuestion("autoLike", "Behaviour", "Allow autonomous likes?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("autoComment", "Behaviour", "Allow autonomous comments?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("autoReply", "Behaviour", "Allow autonomous replies?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("autoDm", "Behaviour", "Allow autonomous DM replies?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("autoFollow", "Behaviour", "Allow autonomous follows?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("autoConnect", "Behaviour", "Allow autonomous connection requests?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("autoPublish", "Behaviour", "Allow autonomous publishing?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("platforms", "Browser", "Enabled platforms", "Comma-separated", MetaQuestionKind.CHOICE, listOf("threads", "threads, facebook", "threads, facebook, linkedin")),
            MetaQuestion("executionMode", "Browser", "Execution mode", kind = MetaQuestionKind.CHOICE, choices = listOf("round-robin", "concurrent")),
            MetaQuestion("dryRun", "Safety", "Start in dry run mode?", "Nothing is posted while dry run is on.", MetaQuestionKind.TOGGLE),
            MetaQuestion("approval", "Safety", "Require approval before side effects?", kind = MetaQuestionKind.TOGGLE),
            MetaQuestion("likes", "Safety", "Max likes / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("comments", "Safety", "Max comments / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("replies", "Safety", "Max replies / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("dms", "Safety", "Max DMs / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("follows", "Safety", "Max follows / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("connects", "Safety", "Max connections / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("publishes", "Safety", "Max publishes / hour", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("scanSeconds", "Safety", "Scan interval (seconds)", kind = MetaQuestionKind.NUMBER),
            MetaQuestion("aiProvider", "Safety", "Primary AI provider", kind = MetaQuestionKind.CHOICE, choices = listOf("antigravity", "openai")),
        )
        if (aiProvider == "openai") {
            list.add(MetaQuestion("openaiApiKey", "Safety", "OpenAI-compatible API key", "Blank keeps the existing key."))
            list.add(MetaQuestion("openaiBaseUrl", "Safety", "OpenAI-compatible base URL"))
        } else {
            list.add(MetaQuestion("antigravityModel", "Safety", "Antigravity model", "Blank = provider default."))
        }
        // Explicit go-live question, last. Defaults safe-off: answering No
        // keeps dry run on and posting disabled.
        list.add(MetaQuestion("goLive", "Go live", "Go live? Posts will really go out.", "No keeps dry run on.", MetaQuestionKind.TOGGLE))
        if (autopilotMode == MetaAutomationMode.JOB) {
            list.add(MetaQuestion("googleAccountEmail", "Job setup", "Google account email"))
            list.add(MetaQuestion("baseResumePath", "Job setup", "Base resume path", "Optional, guest path."))
            list.add(MetaQuestion("applicationMode", "Job setup", "Application mode", kind = MetaQuestionKind.CHOICE, choices = listOf("manual", "auto")))
            list.add(MetaQuestion("minMatchScore", "Job setup", "Minimum AI match score", kind = MetaQuestionKind.NUMBER))
            list.add(MetaQuestion("maxApplicationsPerDay", "Job setup", "Max verified applications / 24h", kind = MetaQuestionKind.NUMBER))
            list.add(MetaQuestion("hasPortfolio", "Job setup", "Already have a portfolio / GitHub / showcase?", kind = MetaQuestionKind.CHOICE, choices = listOf("y", "n")))
            list.add(MetaQuestion("portfolioUrl", "Job setup", "Portfolio URL", "GitHub profile or LinkedIn URL."))
            list.add(MetaQuestion("portfolioConsent", "Job setup", "Portfolio sync", "Let AI generate and sync portfolio projects, or do it manually.", MetaQuestionKind.CHOICE, choices = listOf("manual", "auto")))
        }
        return list
    }

    /** Dry run after the go-live answer is applied. */
    val effectiveDryRun: Boolean get() = if (goLive) false else dryRun

    /** JSON for `node threads-agent.js onboard --answers <file>`. */
    fun buildOnboardAnswersJson(bridgeUrl: String): String {
        val pairs = mutableListOf<Pair<String, String>>()
        fun text(key: String, value: String) {
            if (value.isNotBlank()) pairs.add(key to value)
        }
        text("founderName", founderName)
        text("founderRole", founderRole)
        text("bio", bio)
        text("expertise", expertise)
        text("location", location)
        text("timezone", timezone)
        text("languages", languages)
        text("founderProfile", founderProfile)
        text("threadsUsername", threadsUsername)
        text("github", github)
        text("personalWebsite", personalWebsite)
        text("founderWhatsApp", founderWhatsApp)
        text("companyName", companyName)
        text("companyWebsite", companyWebsite)
        text("companySummary", companySummary)
        text("companyProduct", companyProduct)
        text("audience", audience)
        text("approvedServices", approvedServices)
        text("excludedServices", excludedServices)
        text("aiProvider", aiProvider)
        text("aiModel", aiModel)
        text("antigravityModel", antigravityModel)
        text("openaiApiKey", openaiApiKey)
        text("openaiBaseUrl", openaiBaseUrl)
        val behavior = "\"behavior\":{" +
            "\"voice\":${jsonString(voice)}," +
            "\"objective\":${jsonString(objective)}," +
            "\"cta\":${jsonString(cta)}," +
            "\"forbidden\":${jsonString(forbidden)}," +
            "\"autoLike\":$autoLike," +
            "\"autoComment\":$autoComment," +
            "\"autoReply\":$autoReply," +
            "\"autoDm\":$autoDm," +
            "\"autoFollow\":$autoFollow," +
            "\"autoConnect\":$autoConnect," +
            "\"autoPublish\":$autoPublish}"
        val browser = "\"browser\":{" +
            "\"type\":\"chromix\"," +
            "\"cdpUrl\":${jsonString(bridgeUrl)}," +
            "\"platforms\":${jsonString(platforms)}," +
            "\"mode\":${jsonString(executionMode)}}"
        val safety = "\"safety\":{" +
            "\"dryRun\":$effectiveDryRun," +
            "\"approval\":$approval," +
            "\"likes\":$likes," +
            "\"comments\":$comments," +
            "\"replies\":$replies," +
            "\"dms\":$dms," +
            "\"follows\":$follows," +
            "\"connects\":$connects," +
            "\"publishes\":$publishes," +
            "\"scanSeconds\":$scanSeconds}"
        val flat = pairs.joinToString(",") { (k, v) -> "\"$k\":${jsonString(v)}" }
        return "{${listOf(flat, behavior, browser, safety).filter { it.isNotEmpty() }.joinToString(",")}}"
    }

    /** JSON for `node scripts/setup-job-engine.js --answers <file>`. */
    fun buildJobAnswersJson(): String {
        val pairs = listOf(
            "googleAccountEmail" to googleAccountEmail,
            "baseResumePath" to baseResumePath,
            "applicationMode" to applicationMode,
            "minMatchScore" to minMatchScore.toString(),
            "maxApplicationsPerDay" to maxApplicationsPerDay.toString(),
            "hasPortfolio" to hasPortfolio,
            "portfolioUrl" to portfolioUrl,
            "portfolioConsent" to portfolioConsent,
        )
        return "{${pairs.joinToString(",") { (k, v) -> "\"$k\":${jsonString(v)}" }}}"
    }

    /**
     * .env keys the installer upserts after onboard (and again after job
     * setup, which writes the Termux agy path). The bridge URL is the
     * current project's visible-tab port; the job browser is always the
     * dedicated Chromix instance on 9243.
     */
    fun buildConzyxEnv(bridgeUrl: String): Map<String, String> = mapOf(
        "CONZYX_MODE" to "1",
        "ANTIGRAVITY_CLI_BIN" to MetaAutomationRunner.AGY_GUEST_PATH,
        "ANTIGRAVITY_CLI_PATH" to MetaAutomationRunner.AGY_GUEST_PATH,
        "THREADS_CDP_URL" to bridgeUrl,
        "JOB_BROWSER_CDP_URL" to MetaAutomationRunner.JOB_BROWSER_CDP_URL,
        "JOB_BROWSER_TYPE" to "chromix",
        "BROWSER_TYPE" to "chromix",
        "DRY_RUN" to effectiveDryRun.toString(),
        "APPROVAL_MODE" to approval.toString(),
        "POSTING_ENABLED" to (!effectiveDryRun).toString(),
    )
}

/** Minimal JSON string escaping (no org.json: it is stubbed in unit tests). */
internal fun jsonString(value: String): String {
    val out = StringBuilder("\"")
    for (ch in value) {
        when (ch) {
            '"' -> out.append("\\\"")
            '\\' -> out.append("\\\\")
            '\n' -> out.append("\\n")
            '\r' -> out.append("\\r")
            '\t' -> out.append("\\t")
            else -> if (ch.code < 0x20) out.append("\\u%04x".format(ch.code)) else out.append(ch)
        }
    }
    return out.append("\"").toString()
}
