package androidx.compose.material.icons.filled

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal fun buildAppIcon(name: String, vararg paths: String): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )
    paths.forEach { d ->
        builder.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            pathFillType = PathFillType.NonZero,
            fill = SolidColor(Color.Black)
        )
    }
    return builder.build()
}

private var _accountBalance: ImageVector? = null
val Icons.Filled.AccountBalance: ImageVector
    get() = _accountBalance ?: buildAppIcon(
        "Filled.AccountBalance",
        "M4,10h3v7H4V10z M10.5,10h3v7h-3V10z M2,19h20v3H2V19z M17,10h3v7h-3V10z M12,1L2,6v2h20V6L12,1z"
    ).also { _accountBalance = it }

private var _addBusiness: ImageVector? = null
val Icons.Filled.AddBusiness: ImageVector
    get() = _addBusiness ?: buildAppIcon(
        "Filled.AddBusiness",
        "M15,17h2v-3h1v-2l-1,-5H2l-1,5v2h1v6h9v-6h4V17z M9,18H4v-4h5V18z M2,4h15v2H2V4z",
        "M20,18v-3h-2v3h-3v2h3v3h2v-3h3v-2H20z"
    ).also { _addBusiness = it }

private var _assessment: ImageVector? = null
val Icons.Filled.Assessment: ImageVector
    get() = _assessment ?: buildAppIcon(
        "Filled.Assessment",
        "M19,3H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3z M9,17H7v-7h2V17z M13,17h-2V7h2V17z M17,17h-2v-4h2V17z"
    ).also { _assessment = it }

private var _buildCircle: ImageVector? = null
val Icons.Filled.BuildCircle: ImageVector
    get() = _buildCircle ?: buildAppIcon(
        "Filled.BuildCircle",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2z M16.9,15.49l-1.4,1.4c-0.2,0.2 -0.51,0.2 -0.71,0l-3.41,-3.41c-1.22,0.43 -2.64,0.17 -3.62,-0.81c-1.11,-1.11 -1.3,-2.79 -0.59,-4.1l2.35,2.35l1.41,-1.41L8.58,7.17c1.32,-0.71 2.99,-0.52 4.1,0.59c0.98,0.98 1.24,2.4 0.81,3.62l3.41,3.41C17.09,14.98 17.09,15.3 16.9,15.49z"
    ).also { _buildCircle = it }

private var _business: ImageVector? = null
val Icons.Filled.Business: ImageVector
    get() = _business ?: buildAppIcon(
        "Filled.Business",
        "M12,7V3H2v18h20V7H12z M6,19H4v-2h2V19z M6,15H4v-2h2V15z M6,11H4V9h2V11z M6,7H4V5h2V7z M10,19H8v-2h2V19z M10,15H8v-2h2V15z M10,11H8V9h2V11z M10,7H8V5h2V7z M20,19h-8v-2h2v-2h-2v-2h2v-2h-2V9h8V19z M18,11h-2v2h2V11z M18,15h-2v2h2V15z"
    ).also { _business = it }

private var _dashboard: ImageVector? = null
val Icons.Filled.Dashboard: ImageVector
    get() = _dashboard ?: buildAppIcon(
        "Filled.Dashboard",
        "M3,13h8V3H3V13z M3,21h8v-6H3V21z M13,21h8V11h-8V21z M13,3v6h8V3H13z"
    ).also { _dashboard = it }

private var _gridView: ImageVector? = null
val Icons.Filled.GridView: ImageVector
    get() = _gridView ?: buildAppIcon(
        "Filled.GridView",
        "M3,3h8v8H3V3z M13,3h8v8h-8V3z M3,13h8v8H3V13z M13,13h8v8h-8V13z"
    ).also { _gridView = it }

private var _hub: ImageVector? = null
val Icons.Filled.Hub: ImageVector
    get() = _hub ?: buildAppIcon(
        "Filled.Hub",
        "M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23 0.09,-0.46 0.09,-0.7s-0.04,-0.47 -0.09,-0.7l7.05,-4.11c0.54,0.5 1.25,0.81 2.04,0.81c1.66,0 3,-1.34 3,-3s-1.34,-3 -3,-3s-3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81C7.5,9.31 6.79,9 6,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0 1.5,-0.31 2.04,-0.81l7.12,4.16c-0.05,0.21 -0.08,0.43 -0.08,0.65c0,1.61 1.31,2.92 2.92,2.92s2.92,-1.31 2.92,-2.92S19.61,16.08 18,16.08z"
    ).also { _hub = it }

private var _inventory: ImageVector? = null
val Icons.Filled.Inventory: ImageVector
    get() = _inventory ?: buildAppIcon(
        "Filled.Inventory",
        "M20,2H4C3,2 2,2.9 2,4v3.01C2,7.73 2.43,8.35 3,8.7V20c0,1.1 1.1,2 2,2h14c0.9,0 2,-0.9 2,-2V8.7c0.57,-0.35 1,-0.97 1,-1.69V4C22,2.9 21,2 20,2z M15,14H9v-2h6V14z M20,7H4V4h16V7z"
    ).also { _inventory = it }

private var _inventory2: ImageVector? = null
val Icons.Filled.Inventory2: ImageVector
    get() = _inventory2 ?: Icons.Filled.Inventory.also { _inventory2 = it }

private var _lan: ImageVector? = null
val Icons.Filled.Lan: ImageVector
    get() = _lan ?: buildAppIcon(
        "Filled.Lan",
        "M13,22h8v-7h-3v-4h-5V9h3V2H8v7h3v2H6v4H3v7h8v-7H8v-2h8v2h-3V22z"
    ).also { _lan = it }

private var _people: ImageVector? = null
val Icons.Filled.People: ImageVector
    get() = _people ?: buildAppIcon(
        "Filled.People",
        "M16,11c1.66,0 2.99,-1.34 2.99,-3S17.66,5 16,5c-1.66,0 -3,1.34 -3,3s1.34,3 3,3z M8,11c1.66,0 2.99,-1.34 2.99,-3S9.66,5 8,5C6.34,5 5,6.34 5,8s1.34,3 3,3z M8,13c-2.33,0 -7,1.17 -7,3.5V19h14v-2.5c0,-2.33 -4.67,-3.5 -7,-3.5z M16,13c-0.29,0 -0.62,0.02 -0.97,0.05c1.16,0.84 1.97,1.97 1.97,3.45V19h6v-2.5c0,-2.33 -4.67,-3.5 -7,-3.5z"
    ).also { _people = it }

private var _restore: ImageVector? = null
val Icons.Filled.Restore: ImageVector
    get() = _restore ?: buildAppIcon(
        "Filled.Restore",
        "M13,3c-4.97,0 -9,4.03 -9,9H1l3.89,3.89l0.07,0.14L9,12H6c0,-3.87 3.13,-7 7,-7s7,3.13 7,7s-3.13,7 -7,7c-1.93,0 -3.68,-0.79 -4.94,-2.06l-1.42,1.42C8.27,19.99 10.51,21 13,21c4.97,0 9,-4.03 9,-9S17.97,3 13,3z M12,8v5l4.28,2.54l0.72,-1.21l-3.5,-2.08V8H12z"
    ).also { _restore = it }

private var _rocketLaunch: ImageVector? = null
val Icons.Filled.RocketLaunch: ImageVector
    get() = _rocketLaunch ?: buildAppIcon(
        "Filled.RocketLaunch",
        "M9.19,6.35c-2.04,2.29 -3.44,5.58 -3.57,5.89L2,10.69l4.05,-4.05c0.47,-0.47 1.15,-0.68 1.81,-0.55L9.19,6.35z M11.17,17c0,0 3.74,-1.55 5.89,-3.7c5.4,-5.4 4.5,-9.62 4.21,-10.57c-0.95,-0.3 -5.17,-1.19 -10.57,4.21C8.55,9.09 7,12.83 7,12.83L11.17,17z M17.65,14.81c-2.29,2.04 -5.58,3.44 -5.89,3.57L13.31,22l4.05,-4.05c0.47,-0.47 0.68,-1.15 0.55,-1.81L17.65,14.81z M9,18c0,0.83 -0.34,1.58 -0.88,2.12C6.94,21.3 2,22 2,22s0.7,-4.94 1.88,-6.12C4.42,15.34 5.17,15 6,15C7.66,15 9,16.34 9,18z"
    ).also { _rocketLaunch = it }
