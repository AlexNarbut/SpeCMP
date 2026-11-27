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

    fun item(id: Int): String = "communitymaps_item_$id"

    fun photo(index: Int): String = "communitymaps_photo_$index"

    fun file(id: Int): String = "communitymaps_file_$id"

    fun request(id: Int): String = "communitymaps_request_$id"
}
