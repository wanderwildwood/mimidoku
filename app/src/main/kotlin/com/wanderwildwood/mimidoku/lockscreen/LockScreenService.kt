package com.wanderwildwood.mimidoku.lockscreen

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Whether Android's Accessibility settings offer [LockScreenControls] at all.
 *
 * Where the phone's lock screen has its own player ([SystemLockPlayer]) the strip never draws, so
 * a switch for it there would do nothing. A service already switched on stays listed, so that it
 * can be switched off.
 */
object LockScreenService {
    fun offered(context: Context): Boolean =
        offeredWhen(systemPlayer = SystemLockPlayer.present(), switchedOn = LockScreenControls.isEnabled(context))

    /** Lists the service or takes it off the list, for the system the phone runs now. */
    fun matchPhone(context: Context) {
        runCatching {
            val service = ComponentName(context, LockScreenControls::class.java)
            val wanted = stateFor(offered(context))
            val packages = context.packageManager
            if (packages.getComponentEnabledSetting(service) != wanted) {
                packages.setComponentEnabledSetting(service, wanted, PackageManager.DONT_KILL_APP)
            }
        }
    }

    internal fun offeredWhen(systemPlayer: Boolean, switchedOn: Boolean): Boolean = !systemPlayer || switchedOn

    /** The manifest's own setting, which is on, unless the service has nothing to do here. */
    internal fun stateFor(offered: Boolean): Int =
        if (offered) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
}
