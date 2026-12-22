package com.odysseum04.avcontrol.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.LocalNetwork
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PillStyle
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

/** Android 17: says why the app needs the home network, then asks for it. */
@Composable
internal fun NetworkAccessNotice(vm: AvrViewModel, modifier: Modifier = Modifier) {
    val c = Av.colors
    val activity = LocalActivity.current
    val permission = LocalNetwork.permission ?: return
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.onNetworkAnswer()
        // Android no longer shows its question after two refusals: only its settings can change that.
        if (!granted && activity != null && !activity.shouldShowRequestPermissionRationale(permission)) {
            activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
        }
    }
    Column(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.network_access_title), style = AvType.page, color = c.deep, modifier = Modifier.semantics { heading() })
        Text(
            stringResource(R.string.network_access_body),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp),
            color = c.muted,
            modifier = Modifier.padding(top = 12.dp).widthIn(max = 340.dp),
        )
        PillButton(
            stringResource(R.string.network_access_allow),
            style = PillStyle.HUE,
            height = 64.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        ) { ask.launch(permission) }
    }
}
