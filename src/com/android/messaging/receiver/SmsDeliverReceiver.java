/*
 * Copyright (C) 2015 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.messaging.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;

import com.android.messaging.util.LogUtil;

/**
 * Class that receives incoming SMS messages on KLP+ Devices.
 */
public final class SmsDeliverReceiver extends BroadcastReceiver {
    private static final String TAG = LogUtil.BUGLE_TAG;

    @Override
    public void onReceive(final Context context, final Intent intent) {
        // SmsReceiver.deliverSmsIntent ultimately enqueues a ReceiveSmsMessageAction via
        // ActionServiceImpl, which is a JobIntentService. On Android O+ that uses JobScheduler
        // and, when the messaging app is in the cached state (the common case in HSUM where the
        // user is not currently in the app), the job - and therefore the new-message
        // notification - can be deferred until the user happens to launch the app. Hold the
        // broadcast open with goAsync() and run the work on a background thread so the
        // notification is posted while the SMS_DELIVER wakelock is still held.
        final PendingResult pending = goAsync();
        AsyncTask.THREAD_POOL_EXECUTOR.execute(() -> {
            try {
                SmsReceiver.deliverSmsIntent(context, intent, true /* runInline */);
            } catch (Throwable t) {
                LogUtil.e(TAG, "SmsDeliverReceiver: failed to process SMS_DELIVER", t);
            } finally {
                pending.finish();
            }
        });
    }
}
