package com.fatalium.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private static final String SCRIPT_ASSET = "fatalium.sh";
    private static final String SCRIPT_DEST = "/data/local/tmp/fatalium.sh";

    private TextView log;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 48, 48, 48);

        Button btn = new Button(this);
        btn.setText("Start");

        log = new TextView(this);
        log.setText("Ready");

        ll.addView(btn);
        ll.addView(log);
        setContentView(ll);

        btn.setOnClickListener(v -> run());
    }

    private void run() {
        new Thread(() -> {
            try {
                File tmp = new File(getCacheDir(), SCRIPT_ASSET);
                InputStream in = getAssets().open(SCRIPT_ASSET);
                OutputStream out = new FileOutputStream(tmp);
                byte[] b = new byte[8192];
                int r;
                while ((r = in.read(b)) > 0) out.write(b, 0, r);
                out.close();
                in.close();

                Process p = Runtime.getRuntime().exec("su");
                DataOutputStream os = new DataOutputStream(p.getOutputStream());
                os.writeBytes("cp -f " + tmp.getAbsolutePath() + " " + SCRIPT_DEST + "\n");
                os.writeBytes("chmod 777 " + SCRIPT_DEST + "\n");
                os.writeBytes("killall -9 fatalium.sh 2>/dev/null\n");
                os.writeBytes("nohup " + SCRIPT_DEST + " >/data/local/tmp/fatalium_launch.log 2>&1 &\n");
                os.writeBytes("exit\n");
                os.flush();
                p.waitFor();

                runOnUiThread(() -> log.setText("Started"));
            } catch (Throwable t) {
                runOnUiThread(() -> log.setText("Error: " + t.getMessage()));
            }
        }).start();
    }
}
