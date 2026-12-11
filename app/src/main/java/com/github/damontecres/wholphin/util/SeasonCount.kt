package com.github.damontecres.wholphin.util

import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.itemsApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import java.util.UUID

/**
 * The real number of seasons of a show, specials left out: the server's child count also has the specials and the
 * duplicate seasons of a show that is both streamed and on disk ("6 stagioni" for a show with 3). Null when it has
 * none or the request fails.
 */
suspend fun ApiClient.seasonCount(
    userId: UUID?,
    seriesId: UUID,
): Int? =
    runCatching {
        itemsApi
            .getItems(
                GetItemsRequest(
                    userId = userId,
                    parentId = seriesId,
                    recursive = false,
                    includeItemTypes = listOf(BaseItemKind.SEASON),
                    enableUserData = false,
                    enableImages = false,
                ),
            ).content.items
            .mapNotNull { it.indexNumber?.takeIf { n -> n > 0 } }
            .distinct()
            .size
            .takeIf { it > 0 }
    }.getOrNull()
