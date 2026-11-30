package ru.alarmtrade.specmp.feature.communitymaps.presentation.model

/** `testTag` для ui-test. */
internal object CommunityMapsTags {
    const val RETRY = "communitymaps_retry"
    const val RETRY_MORE = "communitymaps_retry_more"
    const val CHANGE_VEHICLE = "communitymaps_change_vehicle"
    const val PICK_VEHICLE = "communitymaps_pick_vehicle"
    const val MAP = "communitymaps_map"
    const val TABS = "communitymaps_tabs"
    const val NEW_REQUEST = "communitymaps_new_request"
    const val REQUESTS_RETRY = "communitymaps_requests_retry"
    const val REQUEST_RETRY = "communitymaps_request_retry"
    const val REQUEST_SAVE_RETRY = "communitymaps_request_save_retry"
    const val REQUEST_CATALOG = "communitymaps_request_catalog"
    const val REQUEST_SUBMIT = "communitymaps_request_submit"
    const val REQUEST_CONFIRM = "communitymaps_request_confirm"
    const val PHOTO_ADD = "communitymaps_photo_add"
    const val PHOTO_SIGN = "communitymaps_photo_sign"
    const val PHOTO_CAMERA = "communitymaps_photo_camera"
    const val PHOTO_GALLERY = "communitymaps_photo_gallery"
    const val PHOTO_CAPTION = "communitymaps_photo_caption"
    const val PHOTO_NEXT = "communitymaps_photo_next"
    const val PHOTO_DELETE_CONFIRM = "communitymaps_photo_delete_confirm"

    fun item(id: Int): String = "communitymaps_item_$id"

    fun photo(index: Int): String = "communitymaps_photo_$index"

    fun file(id: Int): String = "communitymaps_file_$id"

    fun request(id: Int): String = "communitymaps_request_$id"

    /** Поле формы заявки: `communitymaps_field_title`, `communitymaps_field_phone`… */
    fun field(name: String): String = "communitymaps_field_${name.lowercase()}"

    fun requestPhoto(index: Int): String = "communitymaps_request_photo_$index"

    fun photoMenu(index: Int): String = "communitymaps_photo_menu_$index"

    fun photoRetry(index: Int): String = "communitymaps_photo_retry_$index"

    fun photoDelete(index: Int): String = "communitymaps_photo_delete_$index"
}
