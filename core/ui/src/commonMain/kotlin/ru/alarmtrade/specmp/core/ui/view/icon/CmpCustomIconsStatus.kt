package ru.alarmtrade.specmp.core.ui.view.icon

import androidx.compose.ui.graphics.vector.ImageVector

internal val InfoIcon: ImageVector by lazy {
    outlineIcon(
        "Info",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M12,11V16.5",
        "M11.65,7.75A0.35,0.35 0 1,0 12.35,7.75A0.35,0.35 0 1,0 11.65,7.75Z",
    )
}

internal val WarningIcon: ImageVector by lazy {
    outlineIcon(
        "Warning",
        "M10.27,4.5A2,2 0 0,1 13.73,4.5L21.06,17.5A2,2 0 0,1 19.33,20.5H4.67A2,2 0 0,1 2.94,17.5Z",
        "M12,9.5V13.75",
        "M11.65,16.9A0.35,0.35 0 1,0 12.35,16.9A0.35,0.35 0 1,0 11.65,16.9Z",
    )
}

internal val AlertCircleIcon: ImageVector by lazy {
    outlineIcon(
        "AlertCircle",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M12,7.5V12.75",
        "M11.65,16.25A0.35,0.35 0 1,0 12.35,16.25A0.35,0.35 0 1,0 11.65,16.25Z",
    )
}

internal val ErrorOutlineIcon: ImageVector by lazy {
    outlineIcon(
        "ErrorOutline",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M12,7.5V13",
        "M11.65,16.3A0.35,0.35 0 1,0 12.35,16.3A0.35,0.35 0 1,0 11.65,16.3Z",
    )
}

internal val PriorityHighIcon: ImageVector by lazy {
    outlineIcon(
        "PriorityHigh",
        "M10.4,5.6A1.6,1.6 0 0,1 13.6,5.6L12.9,14A0.9,0.9 0 0,1 11.1,14Z",
        "M11.45,18.8A0.55,0.55 0 1,0 12.55,18.8A0.55,0.55 0 1,0 11.45,18.8Z",
    )
}

internal val HelpOutlineIcon: ImageVector by lazy {
    outlineIcon(
        "HelpOutline",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M9.6,9.4A2.5,2.5 0 1,1 13.3,11.6C12.6,12 12,12.6 12,13.4V13.9",
        "M11.65,17A0.35,0.35 0 1,0 12.35,17A0.35,0.35 0 1,0 11.65,17Z",
        autoMirror = true,
    )
}

internal val CheckCircleIcon: ImageVector by lazy {
    outlineIcon(
        "CheckCircle",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M8,12.3L10.8,15L16,9.5",
    )
}

internal val TaskAltIcon: ImageVector by lazy {
    outlineIcon(
        "TaskAlt",
        "M20.8,10.4A9,9 0 1,1 16.4,4.2",
        "M8.5,11.5L11.8,14.8L20.8,5.3",
    )
}

internal val CancelIcon: ImageVector by lazy {
    outlineIcon(
        "Cancel",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M9,9L15,15M15,9L9,15",
    )
}

internal val BlockIcon: ImageVector by lazy {
    outlineIcon(
        "Block",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M5.6,5.6L18.4,18.4",
    )
}

internal val LockIcon: ImageVector by lazy {
    outlineIcon(
        "Lock",
        "M7,10.5H17A2.5,2.5 0 0,1 19.5,13V18A2.5,2.5 0 0,1 17,20.5H7A2.5,2.5 0 0,1 4.5,18V13A2.5,2.5 0 0,1 7,10.5Z",
        "M8,10.5V7.5A4,4 0 0,1 16,7.5V10.5",
        "M11.5,14.75A0.5,0.5 0 1,0 12.5,14.75A0.5,0.5 0 1,0 11.5,14.75Z",
        "M12,15.5V17.25",
    )
}

internal val LockOpenIcon: ImageVector by lazy {
    outlineIcon(
        "LockOpen",
        "M7,11H17A2.5,2.5 0 0,1 19.5,13.5V18.5A2.5,2.5 0 0,1 17,21H7A2.5,2.5 0 0,1 4.5,18.5V13.5A2.5,2.5 0 0,1 7,11Z",
        "M8,11V7.5A4,4 0 0,1 15.8,6.2",
        "M12,15V17",
    )
}

internal val KeyIcon: ImageVector by lazy {
    outlineIcon(
        "Key",
        "M3.5,16.5A4,4 0 1,0 11.5,16.5A4,4 0 1,0 3.5,16.5Z",
        "M10.33,13.67L20,4M17.5,6.5L19.5,8.5M14.8,9.2L16.3,10.7",
        "M6.25,17.4A0.35,0.35 0 1,0 6.95,17.4A0.35,0.35 0 1,0 6.25,17.4Z",
    )
}

internal val KeyOffIcon: ImageVector by lazy {
    outlineIcon(
        "KeyOff",
        "M9.65,14.35A3.75,3.75 0 0,1 4.35,19.65A3.75,3.75 0 0,1 9.65,14.35",
        "M9.65,14.35L10.37,13.63",
        "M13.63,10.37L20,4",
        "M20,4L21.6,5.6",
        "M17,7L19,9",
        "M3,3L21,21",
    )
}

internal val VpnKeyIcon: ImageVector by lazy {
    outlineIcon(
        "VpnKey",
        "M3,12A4.5,4.5 0 1,0 12,12A4.5,4.5 0 1,0 3,12Z",
        "M7.05,12A0.45,0.45 0 1,0 7.95,12A0.45,0.45 0 1,0 7.05,12Z",
        "M12,12H21",
        "M16.5,12V15.5",
        "M19.5,12V15",
    )
}

internal val SyncLockIcon: ImageVector by lazy {
    outlineIcon(
        "SyncLock",
        "M4.29,9.2A8.2,8.2 0 0,1 19.43,8.53",
        "M17.18,7.71L19.43,8.53L20.25,6.28",
        "M19.71,14.8A8.2,8.2 0 0,1 4.57,15.47",
        "M6.82,16.29L4.57,15.47L3.75,17.72",
        "M10.2,11.5H13.8A1.2,1.2 0 0,1 15,12.7V15.1A1.2,1.2 0 0,1 13.8,16.3H10.2A1.2,1.2 0 0,1 9,15.1V12.7" +
            "A1.2,1.2 0 0,1 10.2,11.5Z",
        "M10.3,11.5V10.2A1.7,1.7 0 0,1 13.7,10.2V11.5",
    )
}

internal val SyncProblemIcon: ImageVector by lazy {
    outlineIcon(
        "SyncProblem",
        "M4.5,12A7.5,7.5 0 0,1 17.6,7.1M19.5,12A7.5,7.5 0 0,1 6.4,16.9",
        "M18.3,3.4V7.4H14.3M5.7,20.6V16.6H9.7",
        "M12,8.6V12.4",
        "M11.7,15.3A0.3,0.3 0 1,0 12.3,15.3A0.3,0.3 0 1,0 11.7,15.3Z",
    )
}

internal val VisibilityIcon: ImageVector by lazy {
    outlineIcon(
        "Visibility",
        "M2.5,12C4.6,7.9 8,5.5 12,5.5S19.4,7.9 21.5,12C19.4,16.1 16,18.5 12,18.5S4.6,16.1 2.5,12Z",
        "M9,12A3,3 0 1,0 15,12A3,3 0 1,0 9,12Z",
    )
}

internal val VisibilityOffIcon: ImageVector by lazy {
    outlineIcon(
        "VisibilityOff",
        "M14.33,18.22C13.58,18.4 12.8,18.5 12,18.5C8,18.5 4.6,16.1 2.5,12C3.15,10.73 3.93,9.62 4.81,8.7",
        "M9.67,5.78C10.42,5.6 11.2,5.5 12,5.5C16,5.5 19.4,7.9 21.5,12C20.85,13.27 20.07,14.38 19.19,15.3",
        "M9.21,13.1C9.51,13.87 10.13,14.49 10.9,14.79",
        "M14.79,10.9C14.49,10.13 13.87,9.51 13.1,9.21",
        "M3.5,3.5L20.5,20.5",
    )
}

internal val HourglassTopIcon: ImageVector by lazy {
    outlineIcon(
        "HourglassTop",
        "M6.5,3.5H17.5",
        "M6.5,20.5H17.5",
        "M8,3.5V6.5C8,8.3 12,10.2 12,12C12,13.8 8,15.7 8,17.5V20.5",
        "M16,3.5V6.5C16,8.3 12,10.2 12,12C12,13.8 16,15.7 16,17.5V20.5",
        "M10,7.3H14L12,9.3Z",
    )
}

internal val HistoryIcon: ImageVector by lazy {
    outlineIcon(
        "History",
        "M5,12A8,8 0 1,1 6.87,17.14",
        "M3.3,10.6L5,12.3L6.7,10.6",
        "M13,8V12.2L15.8,14",
    )
}

internal val ScheduleIcon: ImageVector by lazy {
    outlineIcon(
        "Schedule",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M12,7V12L15.5,14",
    )
}

internal val DateRangeIcon: ImageVector by lazy {
    outlineIcon(
        "DateRange",
        "M6,5H18A2.5,2.5 0 0,1 20.5,7.5V18A2.5,2.5 0 0,1 18,20.5H6A2.5,2.5 0 0,1 3.5,18V7.5A2.5,2.5 0 0,1 6,5Z",
        "M8,3V7M16,3V7",
        "M3.5,10H20.5",
        "M8.8,13.2H15.2A1.8,1.8 0 0,1 17,15A1.8,1.8 0 0,1 15.2,16.8H8.8A1.8,1.8 0 0,1 7,15A1.8,1.8 0 0,1 8.8,13.2Z",
    )
}

internal val PauseCircleIcon: ImageVector by lazy {
    outlineIcon(
        "PauseCircle",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
        "M10,9V15M14,9V15",
    )
}

internal val NotificationsIcon: ImageVector by lazy {
    outlineIcon(
        "Notifications",
        "M6,16.5V11A6,6 0 0,1 18,11V16.5L19.5,18.5H4.5L6,16.5Z",
        "M10,20.75A2.25,2.25 0 0,0 14,20.75",
        "M12,3.5V5",
    )
}

internal val FactCheckIcon: ImageVector by lazy {
    outlineIcon(
        "FactCheck",
        "M5.5,4H18.5A2.5,2.5 0 0,1 21,6.5V17.5A2.5,2.5 0 0,1 18.5,20H5.5A2.5,2.5 0 0,1 3,17.5V6.5A2.5,2.5 0 0,1 5.5,4Z",
        "M6.5,9.2L7.8,10.5L10,8.2",
        "M12.5,9.5H17.5",
        "M6.5,14.2L7.8,15.5L10,13.2",
        "M12.5,14.5H17.5",
        autoMirror = true,
    )
}

internal val ScienceIcon: ImageVector by lazy {
    outlineIcon(
        "Science",
        "M10,3.5V9.2L4.6,18.3A1.5,1.5 0 0,0 5.9,20.5H18.1A1.5,1.5 0 0,0 19.4,18.3L14,9.2V3.5",
        "M8.5,3.5H15.5",
        "M6.9,14.5H17.1",
    )
}

internal val BoltIcon: ImageVector by lazy {
    outlineIcon(
        "Bolt",
        "M13.23,4.68A0.6,0.6 0 0,0 12.16,4.24L5.75,12.53A0.6,0.6 0 0,0 6.22,13.5L10.82,13.5" +
            "A0.6,0.6 0 0,1 11.42,14.17L10.77,19.32A0.6,0.6 0 0,0 11.84,19.76L18.25,11.47A0.6,0.6 0 0,0 17.78,10.5" +
            "L13.18,10.5A0.6,0.6 0 0,1 12.58,9.83L13.23,4.68",
    )
}

internal val WhatshotIcon: ImageVector by lazy {
    outlineIcon(
        "Whatshot",
        "M12,21.5A6.5,6.5 0 0,0 18.5,15C18.5,10.5 15,8 14,3C12.5,5 12,6.5 12,8.5C11,7.5 10.5,6.5 10.5,5.5" +
            "C8,7.5 5.5,10.5 5.5,15A6.5,6.5 0 0,0 12,21.5Z",
        "M12,21.5A2.75,2.75 0 0,1 9.25,18.75C9.25,16.75 12,15 12,13C12,15 14.75,16.75 14.75,18.75" +
            "A2.75,2.75 0 0,1 12,21.5Z",
    )
}

internal val LocalFireDepartmentIcon: ImageVector by lazy {
    outlineIcon(
        "LocalFireDepartment",
        "M12,21C8.4,21 5.5,18.3 5.5,14.7C5.5,11.6 7.4,9.7 8.6,7.6C8.9,9.4 9.7,10.4 10.6,10.9" +
            "C10.6,7.7 11.8,5 14.2,3C14.2,6.2 15.6,7.9 16.8,9.6C17.9,11.1 18.5,12.6 18.5,14.7" +
            "C18.5,18.3 15.6,21 12,21Z",
        "M12,21A2.8,2.8 0 0,1 9.2,18.2C9.2,16.4 10.6,15.4 11.6,13.6C12.1,14.9 12.7,15.4 13.4,15.9" +
            "C14.2,16.5 14.8,17.2 14.8,18.2A2.8,2.8 0 0,1 12,21Z",
    )
}

internal val ChangeHistoryIcon: ImageVector by lazy {
    outlineIcon(
        "ChangeHistory",
        "M10.69,5.82A1.5,1.5 0 0,1 13.31,5.82L19.74,17.26A1.5,1.5 0 0,1 18.44,19.5L5.56,19.5" +
            "A1.5,1.5 0 0,1 4.26,17.26L10.69,5.82",
    )
}

internal val FlareIcon: ImageVector by lazy {
    outlineIcon(
        "Flare",
        "M9.8,12A2.2,2.2 0 1,0 14.2,12A2.2,2.2 0 1,0 9.8,12Z",
        "M16.4,12L21.5,12M15.11,15.11L17.23,17.23M12,16.4L12,21.5M8.89,15.11L6.77,17.23M7.6,12L2.5,12M8.89,8.89" +
            "L6.77,6.77M12,7.6L12,2.5M15.11,8.89L17.23,6.77",
    )
}
