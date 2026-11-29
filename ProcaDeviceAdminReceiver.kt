package com.proca.mdm.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.proca.mdm.data.MdmStorage
import com.proca.mdm.mdm.ChromePolicyManager

class ProcaDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val storage = MdmStorage(context)
        ChromePolicyManager(context).applyPolicy(storage.getPolicy())
        Toast.makeText(context, "Proca MDM Device Admin Enabled", Toast.LENGTH_SHORT).show()
    }

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        val storage = MdmStorage(context)
        ChromePolicyManager(context).applyPolicy(storage.getPolicy())
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context, ProcaDeviceAdminReceiver::class.java)
        }
    }
}
