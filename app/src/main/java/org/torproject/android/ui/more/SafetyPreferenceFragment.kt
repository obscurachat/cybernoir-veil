package org.torproject.android.ui.more

import android.os.Build
import androidx.navigation.fragment.findNavController
import androidx.preference.CheckBoxPreference
import androidx.preference.Preference
import androidx.preference.Preference.OnPreferenceChangeListener
import org.torproject.android.R
import org.torproject.android.ui.core.BaseActivity
import org.torproject.android.util.Prefs
import org.torproject.android.util.sendIntentToService

class SafetyPreferenceFragment : AbstractPreferenceFragment() {
    override fun prefId(): Int = R.xml.safety_prefs
    override fun rootTitleId(): Int = R.string.title_safety

    override fun initPrefs() {
        super.initPrefs()
        val prefFlagSecure = findPreference<CheckBoxPreference>(Prefs.PREF_SECURE_WINDOW_FLAG)

        val passwordCheckbox = findPreference<CheckBoxPreference>(Prefs.PREF_REQUIRE_PASSWORD)
        val biometricCheckbox = findPreference<CheckBoxPreference>(Prefs.PREF_DISALLOW_BIOMETRIC_AUTH)

        prefFlagSecure?.onPreferenceChangeListener =
            OnPreferenceChangeListener { _: Preference?, newValue: Any? ->

                Prefs.isSecureWindow = newValue as Boolean
                (activity as BaseActivity).resetSecureFlags()

                true
            }

        // on Androids lower than API "R" you can't turn off biometric auth so hide it
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            biometricCheckbox?.isVisible = false
        } else {
            biometricCheckbox?.isVisible = passwordCheckbox?.isChecked == true
            passwordCheckbox?.onPreferenceChangeListener =
                OnPreferenceChangeListener { _, newValue ->
                    biometricCheckbox?.isVisible = newValue as Boolean
                    true
                }

        }
        val guard = requireContext().getSharedPreferences("veil_guard", android.content.Context.MODE_PRIVATE)
        findPreference<CheckBoxPreference>("veil_fast_mode")?.apply {
            isChecked = guard.getBoolean("fast_mode", true)
            onPreferenceChangeListener = OnPreferenceChangeListener { _, v ->
                guard.edit().putBoolean("fast_mode", v as Boolean).apply(); true
            }
        }
        findPreference<androidx.preference.ListPreference>("veil_inactivity_days")?.apply {
            value = guard.getInt("inactivity_days", 14).toString()
            onPreferenceChangeListener = OnPreferenceChangeListener { _, v ->
                guard.edit().putInt("inactivity_days", (v as String).toInt()).apply(); true
            }
        }
        findPreference<Preference>("veil_panic")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setMessage(R.string.veil_panic_confirm)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        val ctx = requireContext().applicationContext
                        ctx.sendIntentToService(org.torproject.jni.TorService.ACTION_STOP)
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            (ctx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager).clearApplicationUserData()
                        }, 700)
                    }.show()
                true
            }

        val prefCamoDialog = findPreference<Preference>(Prefs.PREF_KEY_CAMO_DIALOG)
        prefCamoDialog?.onPreferenceClickListener = Preference.OnPreferenceClickListener {
            onBackPressedCallback.isEnabled = false
            findNavController().navigate(R.id.open_camo)
            true
        }

    }
}