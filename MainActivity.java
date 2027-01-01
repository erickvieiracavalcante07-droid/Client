package com.erick.cliente;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.Window;
import android.widget.*;

public class MainActivity extends Activity {
    static final int FUNDO = 0xFF0E0F16, CARTAO = 0xFF1A1C28, DESTAQUE = 0xFF7C5CFF, SUAVE = 0xFF9A9DB5;

    static GradientDrawable forma(int cor, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor);
        g.setCornerRadius(raio);
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView texto(String s, int tamanho, int cor) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(tamanho);
        t.setTextColor(cor);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(FUNDO);
        getWindow().setNavigationBarColor(FUNDO);

        LinearLayout tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        tela.setGravity(Gravity.CENTER);
        tela.setPadding(dp(32), dp(24), dp(32), dp(24));

        TextView logo = texto("M", 36, Color.WHITE);
        logo.setBackground(forma(DESTAQUE, dp(24)));
        tela.addView(logo, new LinearLayout.LayoutParams(dp(88), dp(88)));
        tela.addView(texto("Meu Cliente", 28, Color.WHITE));
        tela.addView(texto("Mira e informações para Minecraft Bedrock", 14, SUAVE));

        TextView iniciar = texto("▶  Iniciar cliente", 18, Color.WHITE);
        iniciar.setBackground(forma(DESTAQUE, dp(16)));
        iniciar.setPadding(0, dp(16), 0, dp(16));
        iniciar.setOnClickListener(v -> iniciar());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(32);
        tela.addView(iniciar, p);

        ScrollView rolagem = new ScrollView(this);
        rolagem.setFillViewport(true);
        rolagem.setBackgroundColor(FUNDO);
        rolagem.addView(tela);
        setContentView(rolagem);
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
