package com.aldrin.unknowncaller;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.ContactsContract;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

import java.util.HashSet;
import java.util.Set;

public class CallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) {
            String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
            String incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);

            if (TelephonyManager.EXTRA_STATE_RINGING.equals(state) && incomingNumber != null && !incomingNumber.isEmpty()) {
                boolean known = isInContacts(context, incomingNumber);
                if (!known) autoAnswer(context);
            }
        }
    }

    private boolean isInContacts(Context ctx, String number) {
        Set<String> items = new HashSet<>();
        try (android.database.Cursor c = ctx.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                null, null, null)) {
            if (c != null) {
                int idx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                while (c.moveToNext()) {
                    String n = c.getString(idx);
                    if (n != null) items.add(n.replace(" ", "").replace("-", ""));
                }
            }
        }
        String target = number.replace(" ", "").replace("-", "");
        for (String s : items) if (s.endsWith(target) || target.endsWith(s)) return true;
        return false;
    }

    private void autoAnswer(Context ctx) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            boolean has = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED;
            if (has) {
                try {
                    TelecomManager tm = (TelecomManager) ctx.getSystemService(Context.TELECOM_SERVICE);
                    if (tm != null) tm.acceptRingingCall();
                } catch (SecurityException ignored) {}
            }
        }
    }
}
