package ru.alarmtrade.specmp.feature.communitymaps.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.mapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.groupRequests

class MapRequestsTransitionsTest {

    @Test
    fun draftsAndRevisionsGoToNeedsActionOthersBelow() {
        val groups = groupRequests(
            listOf(
                mapRequest(1, MapRequestStatus.PUBLISHED, day = 5),
                mapRequest(2, MapRequestStatus.DRAFT, day = 4),
                mapRequest(3, MapRequestStatus.REVIEW, day = 3),
                mapRequest(4, MapRequestStatus.REVISION, day = 2),
                mapRequest(5, MapRequestStatus.REJECTED, day = 1),
                mapRequest(6, MapRequestStatus.UNKNOWN, day = 6),
            ),
        )

        assertEquals(listOf(2, 4), groups.needsAction.map { it.id })
        assertEquals(listOf(6, 1, 3, 5), groups.others.map { it.id })
    }

    @Test
    fun newestFirstAndSameDateByHigherNumber() {
        val groups = groupRequests(
            listOf(
                mapRequest(10, MapRequestStatus.DRAFT, day = 1),
                mapRequest(12, MapRequestStatus.DRAFT, day = 3),
                mapRequest(11, MapRequestStatus.DRAFT, day = 3),
            ),
        )

        assertEquals(listOf(12, 11, 10), groups.needsAction.map { it.id })
    }

    @Test
    fun repeatedRequestIsShownOnce() {
        val groups = groupRequests(
            listOf(mapRequest(7, MapRequestStatus.REVIEW, day = 2), mapRequest(7, MapRequestStatus.REVIEW, day = 2)),
        )

        assertEquals(listOf(7), groups.others.map { it.id })
    }

    @Test
    fun noRequestsIsEmpty() {
        assertTrue(groupRequests(emptyList()).isEmpty)
    }
}
