package androidx.compose.material.icons.rounded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance as FilledAccountBalance
import androidx.compose.material.icons.filled.AddBusiness as FilledAddBusiness
import androidx.compose.material.icons.filled.Assessment as FilledAssessment
import androidx.compose.material.icons.filled.BuildCircle as FilledBuildCircle
import androidx.compose.material.icons.filled.Dashboard as FilledDashboard
import androidx.compose.material.icons.filled.GridView as FilledGridView
import androidx.compose.material.icons.filled.Inventory as FilledInventory
import androidx.compose.material.icons.filled.Lan as FilledLan
import androidx.compose.material.icons.filled.People as FilledPeople
import androidx.compose.material.icons.filled.Restore as FilledRestore
import androidx.compose.material.icons.filled.RocketLaunch as FilledRocketLaunch
import androidx.compose.material.icons.filled.buildAppIcon
import androidx.compose.ui.graphics.vector.ImageVector

val Icons.Rounded.AccountBalance: ImageVector get() = Icons.Filled.FilledAccountBalance
val Icons.Rounded.AddBusiness: ImageVector get() = Icons.Filled.FilledAddBusiness
val Icons.Rounded.Assessment: ImageVector get() = Icons.Filled.FilledAssessment
val Icons.Rounded.BuildCircle: ImageVector get() = Icons.Filled.FilledBuildCircle
val Icons.Rounded.Dashboard: ImageVector get() = Icons.Filled.FilledDashboard
val Icons.Rounded.GridView: ImageVector get() = Icons.Filled.FilledGridView
val Icons.Rounded.Apps: ImageVector get() = Icons.Filled.FilledGridView
val Icons.Rounded.Groups: ImageVector get() = Icons.Filled.FilledPeople
val Icons.Rounded.Inventory: ImageVector get() = Icons.Filled.FilledInventory
val Icons.Rounded.Inventory2: ImageVector get() = Icons.Filled.FilledInventory
val Icons.Rounded.Lan: ImageVector get() = Icons.Filled.FilledLan
val Icons.Rounded.Restore: ImageVector get() = Icons.Filled.FilledRestore
val Icons.Rounded.History: ImageVector get() = Icons.Filled.FilledRestore
val Icons.Rounded.RocketLaunch: ImageVector get() = Icons.Filled.FilledRocketLaunch

private var _addBox: ImageVector? = null
val Icons.Rounded.AddBox: ImageVector
    get() = _addBox ?: buildAppIcon(
        "Rounded.AddBox",
        "M19,3H5C3.89,3 3,3.9 3,5v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3z M17,13h-4v4h-2v-4H7v-2h4V7h2v4h4V13z"
    ).also { _addBox = it }

private var _addCircleOutline: ImageVector? = null
val Icons.Rounded.AddCircleOutline: ImageVector
    get() = _addCircleOutline ?: buildAppIcon(
        "Rounded.AddCircleOutline",
        "M13,7h-2v4H7v2h4v4h2v-4h4v-2h-4V7z M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2z M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8s8,3.59 8,8S16.41,20 12,20z"
    ).also { _addCircleOutline = it }

private var _autoAwesome: ImageVector? = null
val Icons.Rounded.AutoAwesome: ImageVector
    get() = _autoAwesome ?: buildAppIcon(
        "Rounded.AutoAwesome",
        "M19,9l1.25,-2.75L23,5l-2.75,-1.25L19,1l-1.25,2.75L15,5l2.75,1.25L19,9z M11.5,9.5L9,4L6.5,9.5L1,12l5.5,2.5L9,20l2.5,-5.5L17,12L11.5,9.5z M19,15l-1.25,2.75L15,19l2.75,1.25L19,23l1.25,-2.75L23,19l-2.75,-1.25L19,15z"
    ).also { _autoAwesome = it }

private var _backup: ImageVector? = null
val Icons.Rounded.Backup: ImageVector
    get() = _backup ?: buildAppIcon(
        "Rounded.Backup",
        "M19.35,10.04C18.67,6.59 15.64,4 12,4C9.11,4 6.6,5.64 5.35,8.04C2.34,8.36 0,10.91 0,14c0,3.31 2.69,6 6,6h13c2.76,0 5,-2.24 5,-5C24,12.36 21.95,10.22 19.35,10.04z M14,13v4h-4v-4H7l5,-5l5,5H14z"
    ).also { _backup = it }

private var _batteryChargingFull: ImageVector? = null
val Icons.Rounded.BatteryChargingFull: ImageVector
    get() = _batteryChargingFull ?: buildAppIcon(
        "Rounded.BatteryChargingFull",
        "M15.67,4H14V2h-4v2H8.33C7.6,4 7,4.6 7,5.33v15.33C7,21.4 7.6,22 8.33,22h7.33c0.74,0 1.34,-0.6 1.34,-1.33V5.33C17,4.6 16.4,4 15.67,4z M11,20v-5.5H9L13,7v5.5h2L11,20z"
    ).also { _batteryChargingFull = it }

private var _cameraAlt: ImageVector? = null
val Icons.Rounded.CameraAlt: ImageVector
    get() = _cameraAlt ?: buildAppIcon(
        "Rounded.CameraAlt",
        "M12,12m-3.2,0a3.2,3.2 0,1 1,6.4 0a3.2,3.2 0,1 1,-6.4 0",
        "M9,2L7.17,4H4C2.9,4 2,4.9 2,6v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2h-3.17L15,2H9z M12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5s5,2.24 5,5S14.76,17 12,17z"
    ).also { _cameraAlt = it }

private var _category: ImageVector? = null
val Icons.Rounded.Category: ImageVector
    get() = _category ?: buildAppIcon(
        "Rounded.Category",
        "M12,2l-5.5,9h11L12,2z M17.5,13c-2.49,0 -4.5,2.01 -4.5,4.5s2.01,4.5 4.5,4.5s4.5,-2.01 4.5,-4.5S19.99,13 17.5,13z M3,13.5h8v8H3V13.5z"
    ).also { _category = it }

private var _chevronLeft: ImageVector? = null
val Icons.Rounded.ChevronLeft: ImageVector
    get() = _chevronLeft ?: buildAppIcon(
        "Rounded.ChevronLeft",
        "M15.41,7.41L14,6l-6,6l6,6l1.41,-1.41L10.83,12L15.41,7.41z"
    ).also { _chevronLeft = it }

private var _computer: ImageVector? = null
val Icons.Rounded.Computer: ImageVector
    get() = _computer ?: buildAppIcon(
        "Rounded.Computer",
        "M20,18c1.1,0 1.99,-0.9 1.99,-2L22,6c0,-1.1 -0.9,-2 -2,-2H4C2.9,4 2,4.9 2,6v10c0,1.1 0.9,2 2,2H0v2h24v-2H20z M4,6h16v10H4V6z"
    ).also { _computer = it }

val Icons.Rounded.LaptopMac: ImageVector get() = Icons.Rounded.Computer

private var _contentCopy: ImageVector? = null
val Icons.Rounded.ContentCopy: ImageVector
    get() = _contentCopy ?: buildAppIcon(
        "Rounded.ContentCopy",
        "M16,1H4C2.9,1 2,1.9 2,3v14h2V3h12V1z M19,5H8C6.9,5 6,5.9 6,7v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7C21,5.9 20.1,5 19,5z M19,21H8V7h11V21z"
    ).also { _contentCopy = it }

private var _deleteOutline: ImageVector? = null
val Icons.Rounded.DeleteOutline: ImageVector
    get() = _deleteOutline ?: buildAppIcon(
        "Rounded.DeleteOutline",
        "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6V19z M8,9h8v10H8V9z M15.5,4l-1,-1h-5l-1,1H5v2h14V4H15.5z"
    ).also { _deleteOutline = it }

private var _description: ImageVector? = null
val Icons.Rounded.Description: ImageVector
    get() = _description ?: buildAppIcon(
        "Rounded.Description",
        "M14,2H6C4.9,2 4.01,2.9 4.01,4L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2,-0.9 2,-2V8L14,2z M16,18H8v-2h8V18z M16,14H8v-2h8V14z M13,9V3.5L18.5,9H13z"
    ).also { _description = it }

private var _devices: ImageVector? = null
val Icons.Rounded.Devices: ImageVector
    get() = _devices ?: buildAppIcon(
        "Rounded.Devices",
        "M4,6h18V4H4C2.9,4 2,4.9 2,6v11H0v3h14v-3H4V6z M23,8h-6c-0.55,0 -1,0.45 -1,1v10c0,0.55 0.45,1 1,1h6c0.55,0 1,-0.45 1,-1V9C24,8.45 23.55,8 23,8z M22,17h-4v-7h4V17z"
    ).also { _devices = it }

val Icons.Rounded.DevicesOther: ImageVector get() = Icons.Rounded.Devices

private var _dns: ImageVector? = null
val Icons.Rounded.Dns: ImageVector
    get() = _dns ?: buildAppIcon(
        "Rounded.Dns",
        "M20,13H4c-0.55,0 -1,0.45 -1,1v6c0,0.55 0.45,1 1,1h16c0.55,0 1,-0.45 1,-1v-6C21,13.45 20.55,13 20,13z M7,19c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2s2,0.9 2,2S8.1,19 7,19z M20,3H4C3.45,3 3,3.45 3,4v6c0,0.55 0.45,1 1,1h16c0.55,0 1,-0.45 1,-1V4C21,3.45 20.55,3 20,3z M7,9C5.9,9 5,8.1 5,7s0.9,-2 2,-2s2,0.9 2,2S8.1,9 7,9z"
    ).also { _dns = it }

private var _documentScanner: ImageVector? = null
val Icons.Rounded.DocumentScanner: ImageVector
    get() = _documentScanner ?: buildAppIcon(
        "Rounded.DocumentScanner",
        "M7,3H4v3H2V1h5V3z M22,6V1h-5v2h3v3H22z M7,21H4v-3H2v5h5V21z M20,18v3h-3v2h5v-5H20z M19,18c0,1.1 -0.9,2 -2,2H7c-1.1,0 -2,-0.9 -2,-2V6c0,-1.1 0.9,-2 2,-2h10c1.1,0 2,0.9 2,2V18z M15,8H9v2h6V8z M15,11H9v2h6V11z M15,14H9v2h6V14z"
    ).also { _documentScanner = it }

private var _engineering: ImageVector? = null
val Icons.Rounded.Engineering: ImageVector
    get() = _engineering ?: buildAppIcon(
        "Rounded.Engineering",
        "M12,12.75c1.63,0 3.07,0.39 4.24,0.9c1.08,0.48 1.76,1.56 1.76,2.73L18,18H6l0,-1.61c0,-1.18 0.68,-2.26 1.76,-2.73C8.93,13.14 10.37,12.75 12,12.75z M12,4c-2.21,0 -4,1.79 -4,4s1.79,4 4,4s4,-1.79 4,-4S14.21,4 12,4z"
    ).also { _engineering = it }

private var _errorOutline: ImageVector? = null
val Icons.Rounded.ErrorOutline: ImageVector
    get() = _errorOutline ?: buildAppIcon(
        "Rounded.ErrorOutline",
        "M11,15h2v2h-2V15z M11,7h2v6h-2V7z M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2z M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8s8,3.58 8,8S16.42,20 12,20z"
    ).also { _errorOutline = it }

private var _fileDownload: ImageVector? = null
val Icons.Rounded.FileDownload: ImageVector
    get() = _fileDownload ?: buildAppIcon(
        "Rounded.FileDownload",
        "M19,9h-4V3H9v6H5l7,7L19,9z M5,18v2h14v-2H5z"
    ).also { _fileDownload = it }

private var _filterAltOff: ImageVector? = null
val Icons.Rounded.FilterAltOff: ImageVector
    get() = _filterAltOff ?: buildAppIcon(
        "Rounded.FilterAltOff",
        "M19.79,5.61C20.3,4.95 19.83,4 19,4H6.83l7.97,7.97L19.79,5.61z M2.81,2.81L1.39,4.22L10,13v6c0,0.55 0.45,1 1,1h2c0.55,0 1,-0.45 1,-1v-2.17l5.78,5.78l1.41,-1.41L2.81,2.81z"
    ).also { _filterAltOff = it }

private var _flashOff: ImageVector? = null
val Icons.Rounded.FlashOff: ImageVector
    get() = _flashOff ?: buildAppIcon(
        "Rounded.FlashOff",
        "M3.27,3L2,4.27l5,5V13h3v9l3.58,-6.14L17.73,20L19,18.73L3.27,3z M17,10h-4l4,-8H7v2.18l8.46,8.46L17,10z"
    ).also { _flashOff = it }

private var _flashOn: ImageVector? = null
val Icons.Rounded.FlashOn: ImageVector
    get() = _flashOn ?: buildAppIcon(
        "Rounded.FlashOn",
        "M7,2v11h3v9l7,-12h-4l4,-8H7z"
    ).also { _flashOn = it }

private var _handyman: ImageVector? = null
val Icons.Rounded.Handyman: ImageVector
    get() = _handyman ?: buildAppIcon(
        "Rounded.Handyman",
        "M21.67,18.17l-5.3,-5.3h-0.99l-2.54,2.54v0.99l5.3,5.3c0.39,0.39 1.02,0.39 1.41,0l2.12,-2.12C22.06,19.2 22.06,18.56 21.67,18.17z M17.34,10.19l1.41,-1.41l2.12,2.12c1.17,-1.17 1.17,-3.07 0,-4.24l-3.54,-3.54l-1.41,1.41V1.71L15.22,1l-3.54,3.54l0.71,0.71h2.83l-1.41,1.41l1.06,1.06l-2.89,2.89L7.85,6.48V5.06L4.83,2.04L2,4.87l3.03,3.03h1.41l4.13,4.13l-0.85,0.85H7.6l-5.3,5.3c-0.39,0.39 -0.39,1.02 0,1.41l2.12,2.12c0.39,0.39 1.02,0.39 1.41,0l5.3,-5.3v-2.12l5.15,-5.15L17.34,10.19z"
    ).also { _handyman = it }

private var _howToReg: ImageVector? = null
val Icons.Rounded.HowToReg: ImageVector
    get() = _howToReg ?: buildAppIcon(
        "Rounded.HowToReg",
        "M9,17l3,-2.94c-0.39,-0.04 -0.68,-0.06 -1,-0.06c-2.67,0 -8,1.34 -8,4v2h9L9,17z M11,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4S7,5.79 7,8S8.79,12 11,12z M15.47,20.5L12,17l1.4,-1.41l2.07,2.08l5.13,-5.17L22,13.91L15.47,20.5z"
    ).also { _howToReg = it }

private var _linkOff: ImageVector? = null
val Icons.Rounded.LinkOff: ImageVector
    get() = _linkOff ?: buildAppIcon(
        "Rounded.LinkOff",
        "M17,7h-4v1.9h4c1.71,0 3.1,1.39 3.1,3.1c0,1.43 -0.98,2.63 -2.31,2.98l1.46,1.46C20.88,15.61 22,13.95 22,12C22,9.24 19.76,7 17,7z M16,11h-2.19l2,2H16V11z M2,4.27l3.11,3.11C3.29,8.12 2,9.91 2,12c0,2.76 2.24,5 5,5h4v-1.9H7c-1.71,0 -3.1,-1.39 -3.1,-3.1c0,-1.59 1.21,-2.9 2.76,-3.07L8.73,11H8v2h2.73L13,15.27V17h1.73l4.01,4L20,19.74L3.27,3L2,4.27z"
    ).also { _linkOff = it }

private var _meetingRoom: ImageVector? = null
val Icons.Rounded.MeetingRoom: ImageVector
    get() = _meetingRoom ?: buildAppIcon(
        "Rounded.MeetingRoom",
        "M14,6v15H3v-2h2V3h9v1h5v15h2v2h-4V6H14z M10,11v2h2v-2H10z"
    ).also { _meetingRoom = it }

private var _monitor: ImageVector? = null
val Icons.Rounded.Monitor: ImageVector
    get() = _monitor ?: buildAppIcon(
        "Rounded.Monitor",
        "M20,3H4C2.9,3 2,3.9 2,5v11c0,1.1 0.9,2 2,2h3l-1,1v2h12v-2l-1,-1h3c1.1,0 2,-0.9 2,-2V5C22,3.9 21.1,3 20,3z M20,16H4V5h16V16z"
    ).also { _monitor = it }

private var _noPhotography: ImageVector? = null
val Icons.Rounded.NoPhotography: ImageVector
    get() = _noPhotography ?: buildAppIcon(
        "Rounded.NoPhotography",
        "M10.94,8.12L7.48,4.66L9,3h6l1.83,2H20c1.1,0 2,0.9 2,2v12c0,0.05 -0.01,0.1 -0.02,0.16l-5.1,-5.1C16.96,13.71 17,13.36 17,13c0,-2.76 -2.24,-5 -5,-5C11.64,8 11.29,8.04 10.94,8.12z M20.49,23.31L18.17,21H4c-1.1,0 -2,-0.9 -2,-2V7c0,-0.59 0.27,-1.12 0.68,-1.49L0.69,3.51L2.1,2.1l19.8,19.8L20.49,23.31z M14.49,17.32l-1.5,-1.5C12.67,15.92 12.35,16 12,16c-1.66,0 -3,-1.34 -3,-3c0,-0.35 0.08,-0.67 0.19,-0.98l-1.5,-1.5C7.25,11.24 7,12.09 7,13c0,2.76 2.24,5 5,5C12.91,18 13.76,17.75 14.49,17.32z"
    ).also { _noPhotography = it }

private var _notificationsActive: ImageVector? = null
val Icons.Rounded.NotificationsActive: ImageVector
    get() = _notificationsActive ?: buildAppIcon(
        "Rounded.NotificationsActive",
        "M7.58,4.08L6.15,2.65C3.75,4.48 2.17,7.3 2.03,10.5h2C4.18,7.85 5.54,5.53 7.58,4.08z M19.97,10.5h2c-0.15,-3.2 -1.73,-6.02 -4.12,-7.85l-1.42,1.43C18.45,5.53 19.82,7.85 19.97,10.5z M18,11c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2V11z M12,22c1.1,0 2,-0.9 2,-2h-4C10,21.1 10.9,22 12,22z"
    ).also { _notificationsActive = it }

private var _personAdd: ImageVector? = null
val Icons.Rounded.PersonAdd: ImageVector
    get() = _personAdd ?: buildAppIcon(
        "Rounded.PersonAdd",
        "M15,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4s-4,1.79 -4,4S12.79,12 15,12z M6,10V7H4v3H1v2h3v3h2v-3h3v-2H6z M15,14c-2.67,0 -8,1.34 -8,4v2h16v-2C23,15.34 17.67,14 15,14z"
    ).also { _personAdd = it }

private var _print: ImageVector? = null
val Icons.Rounded.Print: ImageVector
    get() = _print ?: buildAppIcon(
        "Rounded.Print",
        "M19,8H5c-1.66,0 -3,1.34 -3,3v6h4v4h12v-4h4v-6C22,9.34 20.66,8 19,8z M16,19H8v-5h8V19z M19,12c-0.55,0 -1,-0.45 -1,-1s0.45,-1 1,-1s1,0.45 1,1S19.55,12 19,12z M18,3H6v4h12V3z"
    ).also { _print = it }

private var _qrCode2: ImageVector? = null
val Icons.Rounded.QrCode2: ImageVector
    get() = _qrCode2 ?: buildAppIcon(
        "Rounded.QrCode2",
        "M15,21h-2v-2h2V21z M13,14h-2v5h2V14z M21,12h-2v4h2V12z M19,10h-2v2h2V10z M7,12H5v2h2V12z M5,10H3v2h2V10z M12,5h2V3h-2V5z M4.5,4.5v3h3v-3H4.5z M9,9H3V3h6V9z M4.5,16.5v3h3v-3H4.5z M9,21H3v-6h6V21z M16.5,4.5v3h3v-3H16.5z M21,9h-6V3h6V9z M19,19v-3l-4,0v2h2v3h4v-2H19z M17,12l-4,0v2h4V12z M13,10H7v2h2v2h2v-2h2V10z M14,9V7h-2V5h-2v4L14,9z"
    ).also { _qrCode2 = it }

private var _qrCodeScanner: ImageVector? = null
val Icons.Rounded.QrCodeScanner: ImageVector
    get() = _qrCodeScanner ?: buildAppIcon(
        "Rounded.QrCodeScanner",
        "M9.5,6.5v3h-3v-3H9.5z M11,5H5v6h6V5z M9.5,14.5v3h-3v-3H9.5z M11,13H5v6h6V13z M17.5,6.5v3h-3v-3H17.5z M19,5h-6v6h6V5z M13,13h1.5v1.5H13V13z M14.5,14.5H16V16h-1.5V14.5z M16,13h1.5v1.5H16V13z M13,16h1.5v1.5H13V16z M14.5,17.5H16V19h-1.5V17.5z M16,16h1.5v1.5H16V16z M17.5,14.5H19V16h-1.5V14.5z M17.5,17.5H19V19h-1.5V17.5z M22,7h-2V4h-3V2h5V7z M22,22v-5h-2v3h-3v2H22z M2,22h5v-2H4v-3H2V22z M2,2v5h2V4h3V2H2z"
    ).also { _qrCodeScanner = it }

private var _remove: ImageVector? = null
val Icons.Rounded.Remove: ImageVector
    get() = _remove ?: buildAppIcon(
        "Rounded.Remove",
        "M19,13H5v-2h14V13z"
    ).also { _remove = it }

private var _router: ImageVector? = null
val Icons.Rounded.Router: ImageVector
    get() = _router ?: buildAppIcon(
        "Rounded.Router",
        "M20.2,5.9l0.8,-0.8C19.6,3.7 17.8,3 16,3s-3.6,0.7 -5,2.1l0.8,0.8C13,4.8 14.5,4.2 16,4.2S19,4.8 20.2,5.9z M19.3,6.7c-0.9,-0.9 -2.1,-1.4 -3.3,-1.4s-2.4,0.5 -3.3,1.4l0.8,0.8c0.7,-0.7 1.6,-1 2.5,-1s1.8,0.3 2.5,1L19.3,6.7z M19,13h-2V9h-2v4H5c-1.1,0 -2,0.9 -2,2v4c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2v-4C21,13.9 20.1,13 19,13z M8,18H6v-2h2V18z M11.5,18h-2v-2h2V18z M15,18h-2v-2h2V18z"
    ).also { _router = it }

private var _save: ImageVector? = null
val Icons.Rounded.Save: ImageVector
    get() = _save ?: buildAppIcon(
        "Rounded.Save",
        "M17,3H5C3.89,3 3,3.9 3,5v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V7L17,3z M12,19c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3s3,1.34 3,3S13.66,19 12,19z M15,9H5V5h10V9z"
    ).also { _save = it }

private var _searchOff: ImageVector? = null
val Icons.Rounded.SearchOff: ImageVector
    get() = _searchOff ?: buildAppIcon(
        "Rounded.SearchOff",
        "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5C16,5.91 13.09,3 9.5,3C6.08,3 3.28,5.64 3.03,9h2.02C5.3,6.75 7.18,5 9.5,5C11.99,5 14,7.01 14,9.5S11.99,14 9.5,14c-0.17,0 -0.33,-0.03 -0.5,-0.05v2.02C9.17,15.99 9.33,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57L14,14.71v0.79l5,4.99L20.49,19L15.5,14z M6.47,10.82L4,13.29l-2.47,-2.47l-0.71,0.71L3.29,14l-2.47,2.47l0.71,0.71L4,14.71l2.47,2.47l0.71,-0.71L4.71,14l2.47,-2.47L6.47,10.82z"
    ).also { _searchOff = it }

private var _sort: ImageVector? = null
val Icons.Rounded.Sort: ImageVector
    get() = _sort ?: buildAppIcon(
        "Rounded.Sort",
        "M3,18h6v-2H3V18z M3,6v2h18V6H3z M3,13h12v-2H3V13z"
    ).also { _sort = it }

private var _swapHoriz: ImageVector? = null
val Icons.Rounded.SwapHoriz: ImageVector
    get() = _swapHoriz ?: buildAppIcon(
        "Rounded.SwapHoriz",
        "M6.99,11L3,15l3.99,4v-3H14v-2H6.99V11z M21,9l-3.99,-4v3H10v2h7.01v3L21,9z"
    ).also { _swapHoriz = it }

private var _tableView: ImageVector? = null
val Icons.Rounded.TableView: ImageVector
    get() = _tableView ?: buildAppIcon(
        "Rounded.TableView",
        "M19,7H9C7.9,7 7,7.9 7,9v10c0,1.1 0.9,2 2,2h10c1.1,0 2,-0.9 2,-2V9C21,7.9 20.1,7 19,7z M19,9v2H9V9H19z M13,15v-2h2v2H13z M15,17v2h-2v-2H15z M11,15H9v-2h2V15z M17,13h2v2h-2V13z M9,17h2v2H9V17z M17,19v-2h2v2H17z M6,17H5c-1.1,0 -2,-0.9 -2,-2V5c0,-1.1 0.9,-2 2,-2h10c1.1,0 2,0.9 2,2v1h-2V5H5v10h1V17z"
    ).also { _tableView = it }

private var _touchApp: ImageVector? = null
val Icons.Rounded.TouchApp: ImageVector
    get() = _touchApp ?: buildAppIcon(
        "Rounded.TouchApp",
        "M9,11.24V7.5C9,6.12 10.12,5 11.5,5S14,6.12 14,7.5v3.74c1.21,-0.81 2,-2.18 2,-3.74C16,5.01 13.99,3 11.5,3S7,5.01 7,7.5C7,9.06 7.79,10.43 9,11.24z M18.84,15.87l-4.54,-2.26c-0.17,-0.07 -0.35,-0.11 -0.54,-0.11H13v-6C13,6.67 12.33,6 11.5,6S10,6.67 10,7.5v10.74l-3.43,-0.72c-0.08,-0.01 -0.15,-0.03 -0.24,-0.03c-0.31,0 -0.59,0.13 -0.79,0.33l-0.79,0.8l4.94,4.94C10.22,23.84 10.85,24 11.5,24h6.79c1.09,0 1.98,-0.8 2.13,-1.88l0.75,-5.27C21.29,16.17 20.23,16.57 18.84,15.87z"
    ).also { _touchApp = it }

private var _verified: ImageVector? = null
val Icons.Rounded.Verified: ImageVector
    get() = _verified ?: buildAppIcon(
        "Rounded.Verified",
        "M23,12l-2.44,-2.79l0.34,-3.69l-3.61,-0.82L15.4,1.5L12,2.96L8.6,1.5L6.71,4.69L3.1,5.5L3.44,9.2L1,12l2.44,2.79l-0.34,3.7l3.61,0.82L8.6,22.5l3.4,-1.47l3.4,1.46l1.89,-3.19l3.61,-0.82l-0.34,-3.69L23,12z M10.09,16.72l-3.8,-3.81l1.48,-1.48l2.32,2.33l5.85,-5.87l1.48,1.48L10.09,16.72z"
    ).also { _verified = it }

private var _verifiedUser: ImageVector? = null
val Icons.Rounded.VerifiedUser: ImageVector
    get() = _verifiedUser ?: buildAppIcon(
        "Rounded.VerifiedUser",
        "M12,1L3,5v6c0,5.55 3.84,10.74 9,12c5.16,-1.26 9,-6.45 9,-12V5L12,1z M10,17l-4,-4l1.41,-1.41L10,14.17l6.59,-6.59L18,9L10,17z"
    ).also { _verifiedUser = it }

private var _warehouse: ImageVector? = null
val Icons.Rounded.Warehouse: ImageVector
    get() = _warehouse ?: buildAppIcon(
        "Rounded.Warehouse",
        "M22,21V7L12,3L2,7v14h5v-9h10v9H22z M11,19H9v2h2V19z M13,16h-2v2h2V16z M15,19h-2v2h2V19z"
    ).also { _warehouse = it }

private var _warningAmber: ImageVector? = null
val Icons.Rounded.WarningAmber: ImageVector
    get() = _warningAmber ?: buildAppIcon(
        "Rounded.WarningAmber",
        "M12,5.99L19.53,19H4.47L12,5.99M12,2L1,21h22L12,2L12,2z M13,16h-2v2h2V16z M13,10h-2v4h2V10z"
    ).also { _warningAmber = it }

private var _uploadFile: ImageVector? = null
val Icons.Rounded.UploadFile: ImageVector
    get() = _uploadFile ?: buildAppIcon(
        "Rounded.UploadFile",
        "M14,2H6C4.9,2 4.01,2.9 4.01,4L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2,-0.9 2,-2V8L14,2z M18,20H6V4h7v5h5V20z M8,15.01l1.41,1.41L11,14.84V19h2v-4.16l1.59,1.59L16,15.01L12.01,11L8,15.01z"
    ).also { _uploadFile = it }

private var _tune: ImageVector? = null
val Icons.Rounded.Tune: ImageVector
    get() = _tune ?: buildAppIcon(
        "Rounded.Tune",
        "M3,17v2h6v-2H3z M3,5v2h10V5H3z M13,21v-2h8v-2h-8v-2h-2v6H13z M7,9v2H3v2h4v2h2V9H7z M21,13v-2H11v2H21z M15,9h2V7h4V5h-4V3h-2V9z"
    ).also { _tune = it }

private var _restartAlt: ImageVector? = null
val Icons.Rounded.RestartAlt: ImageVector
    get() = _restartAlt ?: buildAppIcon(
        "Rounded.RestartAlt",
        "M12,5V2L8,6l4,4V7c3.31,0 6,2.69 6,6c0,2.97 -2.17,5.43 -5,5.91v2.02c3.95,-0.49 7,-3.85 7,-7.93C20,8.58 16.42,5 12,5z M6,13c0,-1.65 0.67,-3.15 1.76,-4.24L6.34,7.34C4.9,8.79 4,10.79 4,13c0,4.08 3.05,7.44 7,7.93v-2.02C8.17,18.43 6,15.97 6,13z"
    ).also { _restartAlt = it }

private var _badge: ImageVector? = null
val Icons.Rounded.Badge: ImageVector
    get() = _badge ?: buildAppIcon(
        "Rounded.Badge",
        "M20,7h-5V4c0,-1.1 -0.9,-2 -2,-2h-2C9.9,2 9,2.9 9,4v3H4C2.9,7 2,7.9 2,9v11c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V9C22,7.9 21.1,7 20,7z M11,4h2v5h-2V4z M20,20H4V9h5c0,1.1 0.9,2 2,2h2c1.1,0 2,-0.9 2,-2h5V20z M9,13.5c0,0.83 -0.67,1.5 -1.5,1.5S6,14.33 6,13.5S6.67,12 7.5,12S9,12.67 9,13.5z M14,13.5h4V15h-4V13.5z M14,16.5h4V18h-4V16.5z M6,18v-0.5c0,-1 2,-1.5 3,-1.5s3,0.5 3,1.5V18H6z"
    ).also { _badge = it }

private var _memory: ImageVector? = null
val Icons.Rounded.Memory: ImageVector
    get() = _memory ?: buildAppIcon(
        "Rounded.Memory",
        "M15,9H9v6h6V9z M13,13h-2v-2h2V13z M21,11V9h-2V7c0,-1.1 -0.9,-2 -2,-2h-2V3h-2v2h-2V3H9v2H7C5.9,5 5,5.9 5,7v2H3v2h2v2H3v2h2v2c0,1.1 0.9,2 2,2h2v2h2v-2h2v2h2v-2h2c1.1,0 2,-0.9 2,-2v-2h2v-2h-2v-2H21z M17,17H7V7h10V17z"
    ).also { _memory = it }

private var _keyboardArrowDown: ImageVector? = null
val Icons.Rounded.KeyboardArrowDown: ImageVector
    get() = _keyboardArrowDown ?: buildAppIcon(
        "Rounded.KeyboardArrowDown",
        "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6l-6,-6L7.41,8.59z"
    ).also { _keyboardArrowDown = it }

private var _radioButtonUnchecked: ImageVector? = null
val Icons.Rounded.RadioButtonUnchecked: ImageVector
    get() = _radioButtonUnchecked ?: buildAppIcon(
        "Rounded.RadioButtonUnchecked",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2z M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8s8,3.58 8,8S16.42,20 12,20z"
    ).also { _radioButtonUnchecked = it }

private var _addAPhoto: ImageVector? = null
val Icons.Rounded.AddAPhoto: ImageVector
    get() = _addAPhoto ?: buildAppIcon(
        "Rounded.AddAPhoto",
        "M3,4V1h2v3h3v2H5v3H3V6H0V4H3z M6,10V7h3V4h7l1.83,2H21c1.1,0 2,0.9 2,2v12c0,1.1 -0.9,2 -2,2H5c-1.1,0 -2,-0.9 -2,-2V10H6z M13,19c2.76,0 5,-2.24 5,-5s-2.24,-5 -5,-5s-5,2.24 -5,5S10.24,19 13,19z M9.8,14c0,1.77 1.43,3.2 3.2,3.2s3.2,-1.43 3.2,-3.2s-1.43,-3.2 -3.2,-3.2S9.8,12.23 9.8,14z"
    ).also { _addAPhoto = it }

val Icons.Rounded.PhotoCamera: ImageVector get() = Icons.Rounded.CameraAlt

private var _usb: ImageVector? = null
val Icons.Rounded.Usb: ImageVector
    get() = _usb ?: buildAppIcon(
        "Rounded.Usb",
        "M15,7v4h1v2h-3V5h2l-3,-4l-3,4h2v8H8v-2.07c0.7,-0.37 1.2,-1.08 1.2,-1.93c0,-1.21 -0.99,-2.2 -2.2,-2.2S4.8,7.79 4.8,9c0,0.85 0.5,1.56 1.2,1.93V13c0,1.11 0.89,2 2,2h3v3.05c-0.71,0.37 -1.2,1.1 -1.2,1.95c0,1.22 0.99,2.2 2.2,2.2s2.2,-0.98 2.2,-2.2c0,-0.85 -0.49,-1.58 -1.2,-1.95V15h3c1.11,0 2,-0.89 2,-2v-2h1V7H15z"
    ).also { _usb = it }

private var _palette: ImageVector? = null
val Icons.Rounded.Palette: ImageVector
    get() = _palette ?: buildAppIcon(
        "Rounded.Palette",
        "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9c0.83,0 1.5,-0.67 1.5,-1.5c0,-0.39 -0.15,-0.74 -0.39,-1.01c-0.23,-0.26 -0.38,-0.61 -0.38,-0.99c0,-0.83 0.67,-1.5 1.5,-1.5H16c2.76,0 5,-2.24 5,-5C21,6.58 16.97,3 12,3z M6.5,12C5.67,12 5,11.33 5,10.5S5.67,9 6.5,9S8,9.67 8,10.5S7.33,12 6.5,12z M9.5,8C8.67,8 8,7.33 8,6.5S8.67,5 9.5,5S11,5.67 11,6.5S10.33,8 9.5,8z M14.5,8C13.67,8 13,7.33 13,6.5S13.67,5 14.5,5S16,5.67 16,6.5S15.33,8 14.5,8z M17.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5S16.67,9 17.5,9S19,9.67 19,10.5S18.33,12 17.5,12z"
    ).also { _palette = it }

private var _lightMode: ImageVector? = null
val Icons.Rounded.LightMode: ImageVector
    get() = _lightMode ?: buildAppIcon(
        "Rounded.LightMode",
        "M12,7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5s5,-2.24 5,-5S14.76,7 12,7z M2,13h2c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1H2c-0.55,0 -1,0.45 -1,1S1.45,13 2,13z M20,13h2c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1h-2c-0.55,0 -1,0.45 -1,1S19.45,13 20,13z M11,2v2c0,0.55 0.45,1 1,1s1,-0.45 1,-1V2c0,-0.55 -0.45,-1 -1,-1S11,1.45 11,2z M11,20v2c0,0.55 0.45,1 1,1s1,-0.45 1,-1v-2c0,-0.55 -0.45,-1 -1,-1S11,19.45 11,20z M5.99,4.58c-0.39,-0.39 -1.03,-0.39 -1.41,0c-0.39,0.39 -0.39,1.03 0,1.41l1.06,1.06c0.39,0.39 1.03,0.39 1.41,0s0.39,-1.03 0,-1.41L5.99,4.58z M18.36,16.95c-0.39,-0.39 -1.03,-0.39 -1.41,0c-0.39,0.39 -0.39,1.03 0,1.41l1.06,1.06c0.39,0.39 1.03,0.39 1.41,0c0.39,-0.39 0.39,-1.03 0,-1.41L18.36,16.95z M19.42,5.99c0.39,-0.39 0.39,-1.03 0,-1.41c-0.39,-0.39 -1.03,-0.39 -1.41,0l-1.06,1.06c-0.39,0.39 -0.39,1.03 0,1.41s1.03,0.39 1.41,0L19.42,5.99z M7.05,18.36c0.39,-0.39 0.39,-1.03 0,-1.41c-0.39,-0.39 -1.03,-0.39 -1.41,0l-1.06,1.06c-0.39,0.39 -0.39,1.03 0,1.41s1.03,0.39 1.41,0L7.05,18.36z"
    ).also { _lightMode = it }

private var _darkMode: ImageVector? = null
val Icons.Rounded.DarkMode: ImageVector
    get() = _darkMode ?: buildAppIcon(
        "Rounded.DarkMode",
        "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9s9,-4.03 9,-9c0,-0.46 -0.04,-0.92 -0.1,-1.36c-0.98,1.37 -2.58,2.26 -4.4,2.26c-2.98,0 -5.4,-2.42 -5.4,-5.4c0,-1.81 0.89,-3.42 2.26,-4.4C12.92,3.04 12.46,3 12,3L12,3z"
    ).also { _darkMode = it }

private var _settingsBrightness: ImageVector? = null
val Icons.Rounded.SettingsBrightness: ImageVector
    get() = _settingsBrightness ?: buildAppIcon(
        "Rounded.SettingsBrightness",
        "M21,3H3C1.9,3 1,3.9 1,5v14c0,1.1 0.9,2 2,2h18c1.1,0 2,-0.9 2,-2V5C23,3.9 22.1,3 21,3z M21,19.01H3V4.99h18V19.01z M8,16h2.5l1.5,1.5l1.5,-1.5H16v-2.5l1.5,-1.5L16,10.5V8h-2.5L12,6.5L10.5,8H8v2.5L6.5,12L8,13.5V16z M12,9c1.66,0 3,1.34 3,3s-1.34,3 -3,3V9z"
    ).also { _settingsBrightness = it }

private var _compareArrows: ImageVector? = null
val Icons.Rounded.CompareArrows: ImageVector
    get() = _compareArrows ?: buildAppIcon(
        "Rounded.CompareArrows",
        "M9.01,14H2v2h7.01v3L13,15l-3.99,-4V14z M14.99,13v-3H22V8h-7.01V5L11,9L14.99,13z"
    ).also { _compareArrows = it }

private var _sync: ImageVector? = null
val Icons.Rounded.Sync: ImageVector
    get() = _sync ?: buildAppIcon(
        "Rounded.Sync",
        "M12,4V1L8,5l4,4V6c3.31,0 6,2.69 6,6c0,1.01 -0.25,1.97 -0.7,2.8l1.46,1.46C19.54,15.03 20,13.57 20,12C20,7.58 16.42,4 12,4z M12,18c-3.31,0 -6,-2.69 -6,-6c0,-1.01 0.25,-1.97 0.7,-2.8L5.24,7.74C4.46,8.97 4,10.43 4,12c0,4.42 3.58,8 8,8v3l4,-4l-4,-4V18z"
    ).also { _sync = it }

private var _stopCircle: ImageVector? = null
val Icons.Rounded.StopCircle: ImageVector
    get() = _stopCircle ?: buildAppIcon(
        "Rounded.StopCircle",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2z M16,16H8V8h8V16z"
    ).also { _stopCircle = it }

private var _playCircle: ImageVector? = null
val Icons.Rounded.PlayCircle: ImageVector
    get() = _playCircle ?: buildAppIcon(
        "Rounded.PlayCircle",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2z M9.5,16.5v-9l7,4.5L9.5,16.5z"
    ).also { _playCircle = it }

private var _folderCopy: ImageVector? = null
val Icons.Rounded.FolderCopy: ImageVector
    get() = _folderCopy ?: buildAppIcon(
        "Rounded.FolderCopy",
        "M3,6H1v13c0,1.1 0.9,2 2,2h17v-2H3V6z M21,4h-7l-2,-2H7C5.9,2 5.01,2.9 5.01,4L5,15c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V6C23,4.9 22.1,4 21,4z M21,15H7V6h14V15z"
    ).also { _folderCopy = it }

val Icons.Rounded.DownloadForOffline: ImageVector get() = Icons.Rounded.FileDownload

private var _wifi: ImageVector? = null
val Icons.Rounded.Wifi: ImageVector
    get() = _wifi ?: buildAppIcon(
        "Rounded.Wifi",
        "M1,9l2,2c4.97,-4.97 13.03,-4.97 18,0l2,-2C16.93,2.93 7.08,2.93 1,9z M9,17l3,3l3,-3C13.35,15.34 10.66,15.34 9,17z M5,13l2,2c2.76,-2.76 7.24,-2.76 10,0l2,-2C15.14,9.14 8.87,9.14 5,13z"
    ).also { _wifi = it }

private var _timeline: ImageVector? = null
val Icons.Rounded.Timeline: ImageVector
    get() = _timeline ?: buildAppIcon(
        "Rounded.Timeline",
        "M23,8c0,1.1 -0.9,2 -2,2c-0.18,0 -0.35,-0.02 -0.51,-0.07l-3.56,3.55C16.98,13.64 17,13.82 17,14c0,1.1 -0.9,2 -2,2s-2,-0.9 -2,-2c0,-0.18 0.02,-0.36 0.07,-0.52l-2.55,-2.55C10.36,10.98 10.18,11 10,11s-0.36,-0.02 -0.52,-0.07l-4.55,4.56C4.98,15.65 5,15.82 5,16c0,1.1 -0.9,2 -2,2s-2,-0.9 -2,-2s0.9,-2 2,-2c0.18,0 0.35,0.02 0.51,0.07l4.56,-4.55C8.02,9.36 8,9.18 8,9c0,-1.1 0.9,-2 2,-2s2,0.9 2,2c0,0.18 -0.02,0.36 -0.07,0.52l2.55,2.55C14.64,12.02 14.82,12 15,12s0.36,0.02 0.52,0.07l3.55,-3.56C19.02,8.35 19,8.18 19,8c0,-1.1 0.9,-2 2,-2S23,6.9 23,8z"
    ).also { _timeline = it }

private var _expandLess: ImageVector? = null
val Icons.Rounded.ExpandLess: ImageVector
    get() = _expandLess ?: buildAppIcon(
        "Rounded.ExpandLess",
        "M12,8l-6,6l1.41,1.41L12,10.83l4.59,4.58L18,14L12,8z"
    ).also { _expandLess = it }

val Icons.Rounded.ExpandMore: ImageVector get() = Icons.Rounded.KeyboardArrowDown

private var _mouse: ImageVector? = null
val Icons.Rounded.Mouse: ImageVector
    get() = _mouse ?: buildAppIcon(
        "Rounded.Mouse",
        "M13,1.07V9h7C20,4.92 16.95,1.56 13,1.07z M4,15c0,4.42 3.58,8 8,8s8,-3.58 8,-8v-4H4V15z M11,1.07C7.05,1.56 4,4.92 4,9h7V1.07z"
    ).also { _mouse = it }

private var _keyboard: ImageVector? = null
val Icons.Rounded.Keyboard: ImageVector
    get() = _keyboard ?: buildAppIcon(
        "Rounded.Keyboard",
        "M20,5H4C2.9,5 2.01,5.9 2.01,7L2,17c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V7C22,5.9 21.1,5 20,5z M11,8h2v2h-2V8z M11,11h2v2h-2V11z M8,8h2v2H8V8z M8,11h2v2H8V11z M7,13H5v-2h2V13z M7,10H5V8h2V10z M16,17H8v-2h8V17z M16,13h-2v-2h2V13z M16,10h-2V8h2V10z M19,13h-2v-2h2V13z M19,10h-2V8h2V10z"
    ).also { _keyboard = it }



