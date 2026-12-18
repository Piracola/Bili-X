package com.android.bilix.app.feature.dynamic

import com.android.bilix.app.core.network.DynamicDeleteRequest
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.data.model.response.DynamicItem
import kotlinx.coroutines.CancellationException

data class DynamicDeleteAction(
    val dynamicId: String,
    val dynType: Int?,
    val rid: String?,
    val label: String,
    val title: String,
    val content: String,
    val confirmText: String,
    val cancelText: String
)

internal fun resolveDynamicDeleteAction(item: DynamicItem): DynamicDeleteAction? {
    val deleteItem = item.modules.module_more
        ?.three_point_items
        ?.firstOrNull { it.type == "THREE_POINT_DELETE" }
        ?: return null
    val params = deleteItem.params
    val dynamicId = params?.dyn_id_str
        ?.takeIf { it.isNotBlank() }
        ?: item.id_str.takeIf { it.isNotBlank() }
        ?: return null

    return DynamicDeleteAction(
        dynamicId = dynamicId,
        dynType = params?.dyn_type?.takeIf { it > 0 },
        rid = params?.rid_str?.takeIf { it.isNotBlank() },
        label = deleteItem.label.takeIf { it.isNotBlank() } ?: "删除",
        title = deleteItem.modal?.title?.takeIf { it.isNotBlank() } ?: "要删除动态吗？",
        content = deleteItem.modal?.content?.takeIf { it.isNotBlank() }
            ?: "动态删除后将无法恢复，请谨慎操作",
        confirmText = deleteItem.modal?.confirm?.takeIf { it.isNotBlank() } ?: "删除",
        cancelText = deleteItem.modal?.cancel?.takeIf { it.isNotBlank() } ?: "取消"
    )
}

internal sealed interface DynamicDeleteResult {
    data object Success : DynamicDeleteResult

    data class Error(val message: String) : DynamicDeleteResult
}

internal suspend fun executeDynamicDelete(
    action: DynamicDeleteAction,
    csrf: String,
): DynamicDeleteResult = try {
    val response = NetworkModule.dynamicApi.deleteDynamic(
        csrf = csrf,
        body = DynamicDeleteRequest(
            dyn_id_str = action.dynamicId,
            dyn_type = action.dynType,
            rid_str = action.rid,
        ),
    )
    if (response.code == 0) {
        DynamicDeleteResult.Success
    } else {
        DynamicDeleteResult.Error(response.message.ifBlank { "删除失败" })
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    DynamicDeleteResult.Error(e.message ?: "网络错误")
}
