package ru.alarmtrade.specmp.core.ui.view.icon

import androidx.compose.ui.graphics.vector.ImageVector

internal val AddIcon: ImageVector by lazy {
    outlineIcon(
        "Add",
        "M12,5V19",
        "M5,12H19",
    )
}

internal val RemoveIcon: ImageVector by lazy {
    outlineIcon(
        "Remove",
        "M5,12H19",
    )
}

internal val EditIcon: ImageVector by lazy {
    outlineIcon(
        "Edit",
        "M4.5,19.5L5.3,15.7L15.3,5.7A2,2 0 0,1 18.3,5.7A2,2 0 0,1 18.3,8.7L8.3,18.7Z",
        "M13.6,7.4L16.6,10.4",
    )
}

internal val EditNoteIcon: ImageVector by lazy {
    outlineIcon(
        "EditNote",
        "M3.5,6.5H14",
        "M3.5,11H11",
        "M3.5,15.5H7.5",
        "M13.75,19.51L20.07,13.2A0.8,0.8 0 0,0 20.07,12.07L18.93,10.93A0.8,0.8 0 0,0 17.8,10.93L11.49,17.25" +
            "L10.77,19.6A0.5,0.5 0 0,0 11.4,20.23L13.75,19.51",
        "M13.75,19.51L11.49,17.25",
    )
}

internal val DeleteIcon: ImageVector by lazy {
    outlineIcon(
        "Delete",
        "M4,6.5H20",
        "M9,6.5V5A1.5,1.5 0 0,1 10.5,3.5H13.5A1.5,1.5 0 0,1 15,5V6.5",
        "M6,6.5L6.9,18.6A2,2 0 0,0 8.9,20.5H15.1A2,2 0 0,0 17.1,18.6L18,6.5",
        "M10,10.5V16.5",
        "M14,10.5V16.5",
    )
}

internal val DeleteSweepIcon: ImageVector by lazy {
    outlineIcon(
        "DeleteSweep",
        "M9.5,6.5H21",
        "M13,6.5V5A1,1 0 0,1 14,4H16.5A1,1 0 0,1 17.5,5V6.5",
        "M11,6.5V18.5A2,2 0 0,0 13,20.5H17.5A2,2 0 0,0 19.5,18.5V6.5",
        "M2.5,10H7",
        "M3.5,13.5H7",
        "M4.5,17H7",
    )
}

internal val ShareIcon: ImageVector by lazy {
    outlineIcon(
        "Share",
        "M15,5.5A2.5,2.5 0 1,0 20,5.5A2.5,2.5 0 1,0 15,5.5Z",
        "M4,12A2.5,2.5 0 1,0 9,12A2.5,2.5 0 1,0 4,12Z",
        "M15,18.5A2.5,2.5 0 1,0 20,18.5A2.5,2.5 0 1,0 15,18.5Z",
        "M8.7,10.7L15.3,6.8",
        "M8.7,13.3L15.3,17.2",
    )
}

internal val SendIcon: ImageVector by lazy {
    outlineIcon(
        "Send",
        "M20.5,3.5L3.5,10.6L10.5,13.5L13.4,20.5Z",
        "M20.5,3.5L10.5,13.5",
        autoMirror = true,
    )
}

internal val DoneIcon: ImageVector by lazy {
    outlineIcon(
        "Done",
        "M5,12.5L9.5,17L19,7.5",
    )
}

internal val DoneAllIcon: ImageVector by lazy {
    outlineIcon(
        "DoneAll",
        "M2.5,12.5L6.5,16.5L15,8",
        "M11,15L12.5,16.5L21,8",
    )
}

internal val CheckIcon: ImageVector by lazy {
    outlineIcon(
        "Check",
        "M5,12.5L9.5,17L19,7.5",
    )
}

internal val ContentCopyIcon: ImageVector by lazy {
    outlineIcon(
        "ContentCopy",
        "M10.5,8.5H18.5A2,2 0 0,1 20.5,10.5V18.5A2,2 0 0,1 18.5,20.5H10.5A2,2 0 0,1 8.5,18.5V10.5A2,2 0 0,1 10.5,8.5Z",
        "M15.5,8.5V5.5C15.5,4.4 14.6,3.5 13.5,3.5H5.5C4.4,3.5 3.5,4.4 3.5,5.5V13.5C3.5,14.6 4.4,15.5 5.5,15.5H8.5",
    )
}

internal val PlayArrowIcon: ImageVector by lazy {
    outlineIcon(
        "PlayArrow",
        "M8,5.6V18.4A1,1 0 0,0 9.5,19.3L19.4,12.9A1,1 0 0,0 19.4,11.1L9.5,4.7A1,1 0 0,0 8,5.6Z",
    )
}

internal val PauseIcon: ImageVector by lazy {
    outlineIcon(
        "Pause",
        "M7.75,5H9A1.25,1.25 0 0,1 10.25,6.25V17.75A1.25,1.25 0 0,1 9,19H7.75A1.25,1.25 0 0,1 6.5,17.75V6.25" +
            "A1.25,1.25 0 0,1 7.75,5Z",
        "M15,5H16.25A1.25,1.25 0 0,1 17.5,6.25V17.75A1.25,1.25 0 0,1 16.25,19H15A1.25,1.25 0 0,1 13.75,17.75" +
            "V6.25A1.25,1.25 0 0,1 15,5Z",
    )
}

internal val StopIcon: ImageVector by lazy {
    outlineIcon(
        "Stop",
        "M8,5.5H16A2.5,2.5 0 0,1 18.5,8V16A2.5,2.5 0 0,1 16,18.5H8A2.5,2.5 0 0,1 5.5,16V8A2.5,2.5 0 0,1 8,5.5Z",
    )
}

internal val SaveIcon: ImageVector by lazy {
    outlineIcon(
        "Save",
        "M3.5,5.5A2,2 0 0,1 5.5,3.5H15.5L20.5,8.5V18.5A2,2 0 0,1 18.5,20.5H5.5A2,2 0 0,1 3.5,18.5Z",
        "M7.5,3.5V7A1,1 0 0,0 8.5,8H14.5A1,1 0 0,0 15.5,7V3.5",
        "M7,20.5V14.5A1,1 0 0,1 8,13.5H16A1,1 0 0,1 17,14.5V20.5",
    )
}

internal val SaveAsIcon: ImageVector by lazy {
    outlineIcon(
        "SaveAs",
        "M10.8,20.5L5.5,20.5C4.4,20.5 3.5,19.6 3.5,18.5L3.5,5.5C3.5,4.4 4.4,3.5 5.5,3.5L15.5,3.5L20.5,8.5L20.5,10.04",
        "M7.5,3.5L7.5,7C7.5,7.55 7.95,8 8.5,8L14.5,8C15.05,8 15.5,7.55 15.5,7L15.5,3.5",
        "M7,20.5L7,14.5C7,13.95 7.45,13.5 8,13.5L15.11,13.5",
        "M13.5,21L14,18.5L19.3,13.2A1.4,1.4 0 0,1 21.3,15.2L16,20.5Z",
    )
}

internal val DownloadIcon: ImageVector by lazy {
    outlineIcon(
        "Download",
        "M12,3.5V15",
        "M7.5,10.5L12,15L16.5,10.5",
        "M4,15.5V18.5A2,2 0 0,0 6,20.5H18A2,2 0 0,0 20,18.5V15.5",
    )
}

internal val DownloadDoneIcon: ImageVector by lazy {
    outlineIcon(
        "DownloadDone",
        "M3.5,15V18.5A2,2 0 0,0 5.5,20.5H18.5A2,2 0 0,0 20.5,18.5V15",
        "M7.5,9L11,12.5L17.5,5.5",
    )
}

internal val UploadIcon: ImageVector by lazy {
    outlineIcon(
        "Upload",
        "M12,15V3.5",
        "M7.5,8L12,3.5L16.5,8",
        "M4,15.5V18.5A2,2 0 0,0 6,20.5H18A2,2 0 0,0 20,18.5V15.5",
    )
}

internal val FileDownloadOffIcon: ImageVector by lazy {
    outlineIcon(
        "FileDownloadOff",
        "M7,20.5L17,20.5",
        "M12,3.5L12,8.75",
        "M12,15.25L12,16.5",
        "M8.5,13L12,16.5L12.62,15.88",
        "M3,3L21,21",
    )
}

internal val AttachFileIcon: ImageVector by lazy {
    outlineIcon(
        "AttachFile",
        "M17.66,11.29L12,16.95A3.5,3.5 45 0,1 7.05,12L14.12,4.93A2.5,2.5 45 0,1 17.66,8.46L10.94,15.18" +
            "A1,1 45 0,1 9.53,13.77L14.47,8.82",
    )
}

internal val AddLinkIcon: ImageVector by lazy {
    outlineIcon(
        "AddLink",
        "M10,16.5H7A4.5,4.5 0 0,1 7,7.5H10",
        "M14,7.5H17A4.5,4.5 0 0,1 21.3,10.6",
        "M8.5,12H15.5",
        "M18.5,14.5V20.5M15.5,17.5H21.5",
    )
}

internal val LinkIcon: ImageVector by lazy {
    outlineIcon(
        "Link",
        "M10,7.5H7.5A4.5,4.5 0 0,0 7.5,16.5H10",
        "M14,7.5H16.5A4.5,4.5 0 0,1 16.5,16.5H14",
        "M8.5,12H15.5",
    )
}

internal val LinkOffIcon: ImageVector by lazy {
    outlineIcon(
        "LinkOff",
        "M4.64,8.53C3.64,9.35 3,10.6 3,12C3,14.49 5.01,16.5 7.5,16.5L10,16.5",
        "M14,7.5L16.5,7.5C18.99,7.5 21,9.51 21,12C21,13.4 20.36,14.65 19.36,15.47",
        "M3.5,3.5L20.5,20.5",
    )
}

internal val FilterAltIcon: ImageVector by lazy {
    outlineIcon(
        "FilterAlt",
        "M4.6,4.5H19.4C20,4.5 20.3,5.2 19.9,5.7L14,12.8V18.4C14,18.8 13.8,19.1 13.5,19.3L11,20.6" +
            "C10.5,20.9 10,20.5 10,20V12.8L4.1,5.7C3.7,5.2 4,4.5 4.6,4.5Z",
    )
}

internal val FilterAltOffIcon: ImageVector by lazy {
    outlineIcon(
        "FilterAltOff",
        "M8.39,4.5L19.4,4.5C20,4.5 20.3,5.2 19.9,5.7L15.22,11.33",
        "M14,17.89L14,18.4C14,18.8 13.8,19.1 13.5,19.3L11,20.6C10.5,20.9 10,20.5 10,20L10,13.89",
        "M3.5,3.5L20.5,20.5",
    )
}

internal val TouchAppIcon: ImageVector by lazy {
    outlineIcon(
        "TouchApp",
        "M9.5,14.8V7A1.5,1.5 0 0,1 12.5,7V11.5",
        "M12.5,11V10.5A1.5,1.5 0 0,1 15.5,10.5V12",
        "M15.5,11.8A1.5,1.5 0 0,1 18.5,11.8V16C18.5,18.8 16.5,21 13.6,21H12.6C11.2,21 10.1,20.4 9.3,19.4" +
            "L5.8,15.3A1.5,1.5 0 0,1 8,13.3L9.5,14.8",
        "M6.7,7A4.3,4.3 0 0,1 15.3,7",
    )
}

internal val BuildIcon: ImageVector by lazy {
    outlineIcon(
        "Build",
        "M16.95,4.93L15.01,6.87L17.13,8.99L19.07,7.05A3.6,3.6 0 1,1 16.95,4.93Z",
        "M13.13,10.87L5.99,18.01",
        "M12.78,14.76L14.76,12.78L18.36,16.38A1.4,1.4 0 0,1 16.38,18.36Z",
        "M13.77,13.77L7.4,7.4",
        "M6.77,8.04L6.06,6.06L8.04,6.77Z",
    )
}

internal val StarIcon: ImageVector by lazy {
    outlineIcon(
        "Star",
        "M11.19,4.4Q12,2.4 12.81,4.4L14.7,9.08L19.73,9.43Q21.89,9.59 20.24,10.98L16.37,14.22L17.59,19.12" +
            "Q18.11,21.21 16.28,20.07L12,17.4L7.72,20.07Q5.89,21.21 6.41,19.12L7.63,14.22L3.76,10.98" +
            "Q2.11,9.59 4.27,9.43L9.3,9.08Z",
    )
}

internal val StarFilledIcon: ImageVector by lazy {
    filledOutlineIcon(
        "StarFilled",
        "M11.19,4.4Q12,2.4 12.81,4.4L14.7,9.08L19.73,9.43Q21.89,9.59 20.24,10.98L16.37,14.22L17.59,19.12" +
            "Q18.11,21.21 16.28,20.07L12,17.4L7.72,20.07Q5.89,21.21 6.41,19.12L7.63,14.22L3.76,10.98" +
            "Q2.11,9.59 4.27,9.43L9.3,9.08Z",
    )
}

internal val VolunteerActivismIcon: ImageVector by lazy {
    outlineIcon(
        "VolunteerActivism",
        "M3.75,12.75H4.75A1,1 0 0,1 5.75,13.75V19.5A1,1 0 0,1 4.75,20.5H3.75A1,1 0 0,1 2.75,19.5V13.75" +
            "A1,1 0 0,1 3.75,12.75Z",
        "M5.75,14H8.75L12.4,15.2A1.45,1.45 0 0,1 11.9,18H9.25",
        "M5.75,19.25L12.6,20.9L19.9,17.9A1.5,1.5 0 0,0 18.9,15.1L13.75,16.75",
        "M15.5,10.34L12.25,7.25A1.67,1.67 0 0,1 15.5,6.5A1.67,1.67 0 0,1 18.75,7.25Z",
    )
}

internal val StarBorderIcon: ImageVector by lazy {
    outlineIcon(
        "StarBorder",
        "M11.54,4Q12,3 12.46,4L14.45,8.33Q14.7,8.88 15.3,8.95L20.04,9.51Q21.13,9.63 20.32,10.38L16.82,13.61" +
            "Q16.37,14.02 16.49,14.61L17.43,19.29Q17.64,20.37 16.68,19.83L12.52,17.49Q12,17.2 11.48,17.49" +
            "L7.32,19.83Q6.36,20.37 6.57,19.29L7.51,14.61Q7.63,14.02 7.18,13.61L3.68,10.38Q2.87,9.63 3.96,9.51" +
            "L8.7,8.95Q9.3,8.88 9.55,8.33Z",
    )
}

internal val TagIcon: ImageVector by lazy {
    outlineIcon(
        "Tag",
        "M3.5,4.5V10.8A2,2 0 0,0 4.1,12.2L12.3,20.4A2,2 0 0,0 15.1,20.4L20.4,15.1A2,2 0 0,0 20.4,12.3L12.2,4.1" +
            "A2,2 0 0,0 10.8,3.5H4.5A1,1 0 0,0 3.5,4.5Z",
        "M6.5,8A1.5,1.5 0 1,0 9.5,8A1.5,1.5 0 1,0 6.5,8Z",
    )
}

internal val PinIcon: ImageVector by lazy {
    outlineIcon(
        "Pin",
        "M5,6.5H19A2.5,2.5 0 0,1 21.5,9V15A2.5,2.5 0 0,1 19,17.5H5A2.5,2.5 0 0,1 2.5,15V9A2.5,2.5 0 0,1 5,6.5Z",
        "M6.95,12A0.55,0.55 0 1,0 8.05,12A0.55,0.55 0 1,0 6.95,12Z",
        "M11.45,12A0.55,0.55 0 1,0 12.55,12A0.55,0.55 0 1,0 11.45,12Z",
        "M15.95,12A0.55,0.55 0 1,0 17.05,12A0.55,0.55 0 1,0 15.95,12Z",
    )
}

internal val PowerSettingsNewIcon: ImageVector by lazy {
    outlineIcon(
        "PowerSettingsNew",
        "M16.59,6.25A8,8 0 1,1 7.41,6.25",
        "M12,3V11.5",
    )
}

internal val ToggleOnIcon: ImageVector by lazy {
    outlineIcon(
        "ToggleOn",
        "M8,6.5H16A5.5,5.5 0 0,1 21.5,12A5.5,5.5 0 0,1 16,17.5H8A5.5,5.5 0 0,1 2.5,12A5.5,5.5 0 0,1 8,6.5Z",
        "M13,12A3,3 0 1,0 19,12A3,3 0 1,0 13,12Z",
    )
}

internal val ToggleOffIcon: ImageVector by lazy {
    outlineIcon(
        "ToggleOff",
        "M8,6.5H16A5.5,5.5 0 0,1 21.5,12A5.5,5.5 0 0,1 16,17.5H8A5.5,5.5 0 0,1 2.5,12A5.5,5.5 0 0,1 8,6.5Z",
        "M5,12A3,3 0 1,0 11,12A3,3 0 1,0 5,12Z",
    )
}

internal val RadioButtonUncheckedIcon: ImageVector by lazy {
    outlineIcon(
        "RadioButtonUnchecked",
        "M3,12A9,9 0 1,0 21,12A9,9 0 1,0 3,12Z",
    )
}
