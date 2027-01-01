package com.erick.cliente;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class OverlayService extends Service {
    private WindowManager wm;
    private Button botao;
    private LinearLayout menu;
    private View mira;
    private TextView hud;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int[] cores = {Color.WHITE, Color.GREEN, Color.RED, Color.CYAN, Color.YELLOW};
    private int cor = 0, tamanho = 12;
    private boolean relogio, bateria, cronometro;
    private long inicio;

    private final Runnable atualizar = new Runnable() {
        public void run() {
            atualizarHud();
            handler.postDelayed(this, 1000);
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel canal = new NotificationChannel("cliente", "Cliente",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(canal);
        startForeground(1, new Notification.Builder(this, "cliente")
                .setContentTitle("Cliente ativo")
                .setSmallIcon(android.R.drawable.ic_menu_compass).build());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        criarMira();
        criarHud();
        criarBotao();
        handler.post(atualizar);
    }

    private WindowManager.LayoutParams params(int gravidade, boolean tocavel) {
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (!tocavel) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        p.gravity = gravidade;
        // Android 12 bloqueia o toque no jogo se a camada for opaca demais
        if (!tocavel) p.alpha = 0.8f;
        if (Build.VERSION.SDK_INT >= 28)
            p.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return p;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void criarMira() {
        mira = new View(this) {
            private final Paint pincel = new Paint();
            @Override protected void onMeasure(int w, int h) {
                setMeasuredDimension(dp(64), dp(64));
            }
            @Override protected void onDraw(Canvas c) {
                pincel.setColor(cores[cor]);
                pincel.setStrokeWidth(dp(2));
                float x = getWidth() / 2f, y = getHeight() / 2f, t = dp(tamanho);
                c.drawLine(x - t, y, x + t, y, pincel);
                c.drawLine(x, y - t, x, y + t, pincel);
            }
        };
        wm.addView(mira, params(Gravity.CENTER, false));
    }

    private void criarHud() {
        hud = new TextView(this);
        hud.setTextColor(Color.WHITE);
        hud.setShadowLayer(4, 1, 1, Color.BLACK);
        WindowManager.LayoutParams p = params(Gravity.TOP | Gravity.CENTER_HORIZONTAL, false);
        p.y = dp(4);
        wm.addView(hud, p);
    }

    private void criarBotao() {
        botao = new Button(this);
        botao.setText("M");
        final WindowManager.LayoutParams p = params(Gravity.TOP | Gravity.START, true);
        p.width = dp(48);
        p.height = dp(48);
        p.y = dp(80);
        botao.setAlpha(0.7f);
        botao.setOnTouchListener(new View.OnTouchListener() {
            float toqueX, toqueY;
            int posX, posY;
            boolean arrastou;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    toqueX = e.getRawX(); toqueY = e.getRawY();
                    posX = p.x; posY = p.y; arrastou = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx = e.getRawX() - toqueX, dy = e.getRawY() - toqueY;
                    if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) arrastou = true;
                    if (arrastou) {
                        p.x = posX + (int) dx; p.y = posY + (int) dy;
                        wm.updateViewLayout(botao, p);
                    }
                } else if (e.getAction() == MotionEvent.ACTION_UP && !arrastou) {
                    alternarMenu();
                }
                return true;
            }
        });
        wm.addView(botao, p);
    }

    private void item(LinearLayout lista, String texto, Runnable acao) {
        Button b = new Button(this);
        b.setText(texto);
        b.setOnClickListener(v -> { acao.run(); mira.invalidate(); atualizarHud(); });
        lista.addView(b);
    }

    private void alternarMenu() {
        if (menu != null) {
            wm.removeView(menu);
            menu = null;
            return;
        }
        menu = new LinearLayout(this);
        menu.setBackgroundColor(0xEE101018);
        ScrollView rolagem = new ScrollView(this);
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        rolagem.addView(lista);
        menu.addView(rolagem);
        item(lista, "Mira: ligar/desligar", () ->
                mira.setVisibility(mira.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        item(lista, "Mira: cor", () -> cor = (cor + 1) % cores.length);
        item(lista, "Mira: tamanho", () -> tamanho = tamanho >= 24 ? 6 : tamanho + 3);
        item(lista, "Relógio", () -> relogio = !relogio);
        item(lista, "Bateria", () -> bateria = !bateria);
        item(lista, "Cronômetro", () -> {
            cronometro = !cronometro;
            inicio = SystemClock.elapsedRealtime();
        });
        item(lista, "Fechar menu", this::alternarMenu);
        item(lista, "Sair do cliente", this::stopSelf);
        wm.addView(menu, params(Gravity.CENTER, true));
    }

    private void atualizarHud() {
        StringBuilder s = new StringBuilder();
        if (relogio) s.append(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date())).append("   ");
        if (bateria) {
            BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
            s.append(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).append("%   ");
        }
        if (cronometro) {
            long seg = (SystemClock.elapsedRealtime() - inicio) / 1000;
            s.append(String.format(Locale.US, "%02d:%02d", seg / 60, seg % 60));
        }
        hud.setText(s.toString());
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(atualizar);
        if (menu != null) wm.removeView(menu);
        wm.removeView(botao);
        wm.removeView(mira);
        wm.removeView(hud);
        super.onDestroy();
    }
}
