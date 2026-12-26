package com.example.ui.util

import com.example.data.model.Post

/**
 * Helper utility for generating shareable links and formatted text for community posts.
 */
object PostShareHelper {

    private const val BASE_POST_URL =
        "https://ais-pre-jdm6zkplpuiiryhwe3dvph-14339490192.europe-west2.run.app/posts"

    /**
     * Builds a canonical shareable link for a given post ID.
     */
    fun buildPostUrl(postId: String): String {
        val cleanId = postId.trim()
        return if (cleanId.isNotEmpty()) {
            "$BASE_POST_URL/$cleanId"
        } else {
            BASE_POST_URL
        }
    }

    /**
     * Builds the share payload text combining author attribution, content, and post URL.
     */
    fun buildShareText(post: Post): String {
        val author = post.authorName.ifBlank { "فني كهرباء" }
        val url = buildPostUrl(post.id)
        val content = post.content.trim()
        return buildString {
            append("منشور بواسطة $author في مجتمع أدوات الكهرباء:\n\n")
            if (content.isNotEmpty()) {
                append(content)
                append("\n\n")
            }
            append("رابط المنشور:\n")
            append(url)
        }
    }
}
