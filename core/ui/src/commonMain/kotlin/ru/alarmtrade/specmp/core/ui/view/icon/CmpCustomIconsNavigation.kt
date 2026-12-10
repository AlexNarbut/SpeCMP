package ru.alarmtrade.specmp.core.ui.view.icon

import androidx.compose.ui.graphics.vector.ImageVector

internal val ArrowBackIcon: ImageVector by lazy {
    outlineIcon(
        "ArrowBack",
        "M19.5,12L4.5,12",
        "M10.5,6L4.5,12L10.5,18",
        autoMirror = true,
    )
}

internal val ArrowForwardIcon: ImageVector by lazy {
    outlineIcon(
        "ArrowForward",
        "M4.5,12L19.5,12",
        "M13.5,6L19.5,12L13.5,18",
        autoMirror = true,
    )
}

internal val ArrowDropDownIcon: ImageVector by lazy {
    outlineIcon(
        "ArrowDropDown",
        "M8,10H16L12,14.5Z",
    )
}

internal val ChevronLeftIcon: ImageVector by lazy {
    outlineIcon(
        "ChevronLeft",
        "M14.5,18.5L8,12L14.5,5.5",
        autoMirror = true,
    )
}

internal val ChevronRightIcon: ImageVector by lazy {
    outlineIcon(
        "ChevronRight",
        "M9.5,5.5L16,12L9.5,18.5",
        autoMirror = true,
    )
}

internal val KeyboardArrowDownIcon: ImageVector by lazy {
    outlineIcon(
        "KeyboardArrowDown",
        "M18.5,9.5L12,16L5.5,9.5",
    )
}

internal val KeyboardArrowUpIcon: ImageVector by lazy {
    outlineIcon(
        "KeyboardArrowUp",
        "M5.5,14.5L12,8L18.5,14.5",
    )
}

internal val KeyboardDoubleArrowDownIcon: ImageVector by lazy {
    outlineIcon(
        "KeyboardDoubleArrowDown",
        "M7,6.5L12,11.5L17,6.5",
        "M7,12.5L12,17.5L17,12.5",
    )
}

internal val KeyboardDoubleArrowUpIcon: ImageVector by lazy {
    outlineIcon(
        "KeyboardDoubleArrowUp",
        "M7,17.5L12,12.5L17,17.5",
        "M7,11.5L12,6.5L17,11.5",
    )
}

internal val MenuIcon: ImageVector by lazy {
    outlineIcon(
        "Menu",
        "M4,7H20",
        "M4,12H20",
        "M4,17H20",
    )
}

internal val MoreVertIcon: ImageVector by lazy {
    outlineIcon(
        "MoreVert",
        "M11.35,5.5A0.65,0.65 0 1,0 12.65,5.5A0.65,0.65 0 1,0 11.35,5.5Z",
        "M11.35,12A0.65,0.65 0 1,0 12.65,12A0.65,0.65 0 1,0 11.35,12Z",
        "M11.35,18.5A0.65,0.65 0 1,0 12.65,18.5A0.65,0.65 0 1,0 11.35,18.5Z",
    )
}

internal val CloseIcon: ImageVector by lazy {
    outlineIcon(
        "Close",
        "M6,6L18,18",
        "M18,6L6,18",
    )
}

internal val HomeIcon: ImageVector by lazy {
    outlineIcon(
        "Home",
        "M3.5,11L12,4L20.5,11",
        "M5.75,9.5V19A1.5,1.5 0 0,0 7.25,20.5H10V15.5H14V20.5H16.75A1.5,1.5 0 0,0 18.25,19V9.5",
    )
}

internal val OpenInNewIcon: ImageVector by lazy {
    outlineIcon(
        "OpenInNew",
        "M19.5,13.5V18C19.5,19.1 18.6,20 17.5,20H6C4.9,20 4,19.1 4,18V6.5C4,5.4 4.9,4.5 6,4.5H10.5",
        "M14.5,3.5H20.5V9.5",
        "M20.5,3.5L11.5,12.5",
        autoMirror = true,
    )
}

internal val ExitToAppIcon: ImageVector by lazy {
    outlineIcon(
        "ExitToApp",
        "M10,4H6.5C5.4,4 4.5,4.9 4.5,6V18C4.5,19.1 5.4,20 6.5,20H10",
        "M9.5,12H20.5",
        "M17,8.5L20.5,12L17,15.5",
        autoMirror = true,
    )
}

internal val UnfoldLessIcon: ImageVector by lazy {
    outlineIcon(
        "UnfoldLess",
        "M7.5,4.5L12,9L16.5,4.5",
        "M7.5,19.5L12,15L16.5,19.5",
    )
}

internal val UnfoldMoreIcon: ImageVector by lazy {
    outlineIcon(
        "UnfoldMore",
        "M7.5,9L12,4.5L16.5,9",
        "M7.5,15L12,19.5L16.5,15",
    )
}

internal val ZoomOutMapIcon: ImageVector by lazy {
    outlineIcon(
        "ZoomOutMap",
        "M3.5,8.5V3.5H8.5",
        "M3.5,3.5L9,9",
        "M20.5,8.5V3.5H15.5",
        "M20.5,3.5L15,9",
        "M20.5,15.5V20.5H15.5",
        "M20.5,20.5L15,15",
        "M3.5,15.5V20.5H8.5",
        "M3.5,20.5L9,15",
    )
}

internal val ZoomInIcon: ImageVector by lazy {
    outlineIcon(
        "ZoomIn",
        "M4,10.5A6.5,6.5 0 1,0 17,10.5A6.5,6.5 0 1,0 4,10.5Z",
        "M15.2,15.2L20,20",
        "M8,10.5H13",
        "M10.5,8V13",
    )
}

internal val ZoomOutIcon: ImageVector by lazy {
    outlineIcon(
        "ZoomOut",
        "M4,10.5A6.5,6.5 0 1,0 17,10.5A6.5,6.5 0 1,0 4,10.5Z",
        "M15.2,15.2L20,20",
        "M8,10.5H13",
    )
}

internal val SwapHorizIcon: ImageVector by lazy {
    outlineIcon(
        "SwapHoriz",
        "M4,8H19.5",
        "M16,4.5L19.5,8L16,11.5",
        "M20,16H4.5",
        "M8,12.5L4.5,16L8,19.5",
    )
}

internal val ArrowCircleUpIcon: ImageVector by lazy {
    outlineIcon(
        "ArrowCircleUp",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M12,16.5V7.5",
        "M8.3,11.2L12,7.5L15.7,11.2",
    )
}

internal val RedoIcon: ImageVector by lazy {
    outlineIcon(
        "Redo",
        "M20,9.5H9.5A5,5 0 0,0 9.5,19.5H13",
        "M16,5.5L20,9.5L16,13.5",
        autoMirror = true,
    )
}

internal val ReplayIcon: ImageVector by lazy {
    outlineIcon(
        "Replay",
        "M12,4.5A8,8 0 1,1 5.45,7.91",
        "M13.84,2.66L12,4.5L13.84,6.34",
    )
}

internal val RefreshIcon: ImageVector by lazy {
    outlineIcon(
        "Refresh",
        "M19.5,12A7.5,7.5 0 1,1 17.3,6.7",
        "M18.25,3.5V7.4H14.35",
    )
}

internal val SyncIcon: ImageVector by lazy {
    outlineIcon(
        "Sync",
        "M4.29,9.2A8.2,8.2 0 0,1 19.43,8.53",
        "M17.18,7.71L19.43,8.53L20.25,6.28",
        "M19.71,14.8A8.2,8.2 0 0,1 4.57,15.47",
        "M6.82,16.29L4.57,15.47L3.75,17.72",
    )
}

internal val AutorenewIcon: ImageVector by lazy {
    outlineIcon(
        "Autorenew",
        "M20.5,12A8.5,8.5 0 1,1 18.5,6.5",
        "M18.8,2.6V6.7H14.7",
    )
}

internal val RestartAltIcon: ImageVector by lazy {
    outlineIcon(
        "RestartAlt",
        "M4,12A8,8 0 1,0 6.3,6.3L4,8.5",
        "M4,4V8.5H8.5",
    )
}

internal val AssignmentReturnIcon: ImageVector by lazy {
    outlineIcon(
        "AssignmentReturn",
        "M9,4H6A1.5,1.5 0 0,0 4.5,5.5V19.5A1.5,1.5 0 0,0 6,21H18A1.5,1.5 0 0,0 19.5,19.5V5.5A1.5,1.5 0 0,0 18,4H15",
        "M10,2.5H14A1,1 0 0,1 15,3.5V4.5A1,1 0 0,1 14,5.5H10A1,1 0 0,1 9,4.5V3.5A1,1 0 0,1 10,2.5Z",
        "M15.5,13H8.5",
        "M11.5,10L8.5,13L11.5,16",
        autoMirror = true,
    )
}

internal val ListIcon: ImageVector by lazy {
    outlineIcon(
        "List",
        "M4.55,6.5A0.45,0.45 0 1,0 5.45,6.5A0.45,0.45 0 1,0 4.55,6.5Z",
        "M4.55,12A0.45,0.45 0 1,0 5.45,12A0.45,0.45 0 1,0 4.55,12Z",
        "M4.55,17.5A0.45,0.45 0 1,0 5.45,17.5A0.45,0.45 0 1,0 4.55,17.5Z",
        "M9,6.5H20",
        "M9,12H20",
        "M9,17.5H20",
        autoMirror = true,
    )
}

internal val FilterListIcon: ImageVector by lazy {
    outlineIcon(
        "FilterList",
        "M4,7H20M7,12H17M10,17H14",
    )
}

internal val TuneIcon: ImageVector by lazy {
    outlineIcon(
        "Tune",
        "M3,6H13",
        "M17,6H21",
        "M13,6A2,2 0 1,0 17,6A2,2 0 1,0 13,6Z",
        "M3,12H7",
        "M11,12H21",
        "M7,12A2,2 0 1,0 11,12A2,2 0 1,0 7,12Z",
        "M3,18H15",
        "M19,18H21",
        "M15,18A2,2 0 1,0 19,18A2,2 0 1,0 15,18Z",
    )
}

internal val SettingsIcon: ImageVector by lazy {
    outlineIcon(
        "Settings",
        "M9.43,5.36Q10.26,5.01 10.33,4.11L10.37,3.53Q10.44,2.63 11.34,2.63L12.66,2.63Q13.56,2.63 13.63,3.53" +
            "L13.67,4.11Q13.74,5.01 14.57,5.36L14.88,5.49Q15.71,5.83 16.4,5.24L16.84,4.86Q17.52,4.27 18.16,4.91" +
            "L19.09,5.84Q19.73,6.48 19.14,7.16L18.76,7.6Q18.17,8.29 18.51,9.12L18.64,9.43Q18.99,10.26 19.89,10.33" +
            "L20.47,10.37Q21.37,10.44 21.37,11.34L21.37,12.66Q21.37,13.56 20.47,13.63L19.89,13.67" +
            "Q18.99,13.74 18.64,14.57L18.51,14.88Q18.17,15.71 18.76,16.4L19.14,16.84Q19.73,17.52 19.09,18.16" +
            "L18.16,19.09Q17.52,19.73 16.84,19.14L16.4,18.76Q15.71,18.17 14.88,18.51L14.57,18.64" +
            "Q13.74,18.99 13.67,19.89L13.63,20.47Q13.56,21.37 12.66,21.37L11.34,21.37Q10.44,21.37 10.37,20.47" +
            "L10.33,19.89Q10.26,18.99 9.43,18.64L9.12,18.51Q8.29,18.17 7.6,18.76L7.16,19.14Q6.48,19.73 5.84,19.09" +
            "L4.91,18.16Q4.27,17.52 4.86,16.84L5.24,16.4Q5.83,15.71 5.49,14.88L5.36,14.57Q5.01,13.74 4.11,13.67" +
            "L3.53,13.63Q2.63,13.56 2.63,12.66L2.63,11.34Q2.63,10.44 3.53,10.37L4.11,10.33Q5.01,10.26 5.36,9.43" +
            "L5.49,9.12Q5.83,8.29 5.24,7.6L4.86,7.16Q4.27,6.48 4.91,5.84L5.84,4.91Q6.48,4.27 7.16,4.86L7.6,5.24" +
            "Q8.29,5.83 9.12,5.49Z",
        "M9,12A3,3 0 1,0 15,12A3,3 0 1,0 9,12Z",
    )
}

internal val LanguageIcon: ImageVector by lazy {
    outlineIcon(
        "Language",
        "M2.5,12A9.5,9.5 0 1,0 21.5,12A9.5,9.5 0 1,0 2.5,12Z",
        "M8,12A4,9.5 0 1,0 16,12A4,9.5 0 1,0 8,12Z",
        "M3,9H21",
        "M3,15H21",
    )
}

internal val SearchIcon: ImageVector by lazy {
    outlineIcon(
        "Search",
        "M4,10.5A6.5,6.5 0 1,0 17,10.5A6.5,6.5 0 1,0 4,10.5Z",
        "M15.2,15.2L20,20",
    )
}

internal val ManageSearchIcon: ImageVector by lazy {
    outlineIcon(
        "ManageSearch",
        "M3,6.5H9",
        "M3,12H7",
        "M3,17.5H9",
        "M10.5,11.5A4.5,4.5 0 1,0 19.5,11.5A4.5,4.5 0 1,0 10.5,11.5Z",
        "M18.3,14.8L21,17.5",
        autoMirror = true,
    )
}

internal val SearchOffIcon: ImageVector by lazy {
    outlineIcon(
        "SearchOff",
        "M4,10.5A6.5,6.5 0 1,0 17,10.5A6.5,6.5 0 1,0 4,10.5Z",
        "M15.18,15.18L20.5,20.5",
        "M8.5,8.5L12.5,12.5",
        "M12.5,8.5L8.5,12.5",
    )
}
