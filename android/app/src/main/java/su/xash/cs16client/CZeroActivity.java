package su.xash.cs16client;

import android.app.Activity;
import android.os.Bundle;

public class CZeroActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LicenseGate.launch(this, "czero");
    }
}
