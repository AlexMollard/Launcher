package com.alexmollard.launcher.releases

import com.alexmollard.launcher.content.Story
import java.util.Locale

/** A deliberately broad announcement filter, not a claim of exhaustive model detection. */
internal fun isModelAnnouncement(title: String): Boolean {
    val text = title.lowercase(Locale.ROOT)
    if (Regex("\\b(partnership|partners with|funding|raises|policy|office|hiring|tutorial|how to|benchmarking|case study)\\b").containsMatchIn(text)) return false
    val model = Regex("\\b(model|models|llm|llms|gpt[ -]?\\d|o[134]\\b|claude|gemini|gemma|llama|muse|deepseek|qwen|grok|mistral|ministral|mixtral|codestral|devstral|pixtral|voxtral|magistral|leanstral|timestral|robostral|phi[ -]?\\d|mai[ -]|nemotron|kimi|glm[ -]?\\d|command[ -][ar]|sora|veo|imagen|flux|stable diffusion|seedance|seedream|olmo|smollm)\\b").containsMatchIn(text)
    val release = Regex("\\b(introduc|announc|releas|launch|unveil|new|next generation|available|open.weight|open.source|preview|upgrad|meet|welcome)\\w*").containsMatchIn(text)
    val version = Regex("\\b(gpt|claude|gemini|gemma|llama|deepseek|qwen|grok|mistral|phi|nemotron|kimi|glm|olmo|smollm)[a-z -]*[0-9]").containsMatchIn(text)
    return version || (model && release)
}

/** Never drop unread entries when a publisher rotates its feed or a refresh fails. */
internal fun mergeReleases(saved: List<Story>, incoming: List<Story>): List<Story> =
    (saved + incoming).distinctBy { it.id }.sortedByDescending { it.publishedAt }

internal data class ReleaseGroup(val key: String, val entries: List<Story>, val unreadCount: Int)

/** Only collapse exact repeated headlines from the same publisher; preserve every link and ID. */
internal fun groupReleases(entries: List<Story>, read: Set<String>, includeRead: Boolean): List<ReleaseGroup> =
    entries.distinctBy { it.id }.sortedByDescending { it.publishedAt }
        .groupBy { it.source.lowercase(Locale.ROOT) + "\n" + it.title.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT) }
        .map { (key, stories) -> ReleaseGroup(key, stories, stories.count { it.id !in read }) }
        .filter { includeRead || it.unreadCount > 0 }
