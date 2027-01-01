package com.erick.cliente;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        tela.setGravity(Gravity.CENTER);
        Button iniciar = new Button(this);
        iniciar.setText("Iniciar cliente");
        iniciar.setOnClickListener(v -> iniciar());
        tela.addView(iniciar);
        setContentView(tela);
    }

    private void iniciar() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Libere a permissão e volte aqui", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        startForegroundService(new Intent(this, OverlayService.class));
        Intent jogo = getPackageManager().getLaunchIntentForPackage("com.mojang.minecraftpe");
        if (jogo != null) startActivity(jogo);
        else moveTaskToBack(true);
    }

}
