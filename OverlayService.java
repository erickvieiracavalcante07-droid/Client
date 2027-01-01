package com.erick.cliente;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class OverlayService extends Service {
    private WindowManager wm;
    private TextView botao;
    private View menu;
    private Context tema;
    private boolean miraAtiva = true;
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
        tema = new ContextThemeWrapper(this, android.R.style.Theme_Material);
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
        hud.setTextSize(13);
        hud.setPadding(dp(12), dp(4), dp(12), dp(4));
        hud.setBackground(MainActivity.forma(0xB30E0F16, dp(20)));
        hud.setVisibility(View.GONE);
        WindowManager.LayoutParams p = params(Gravity.TOP | Gravity.CENTER_HORIZONTAL, false);
        p.y = dp(4);
        wm.addView(hud, p);
    }

    private void criarBotao() {
        botao = new TextView(this);
        botao.setText("M");
        botao.setTextSize(20);
        botao.setTextColor(Color.WHITE);
        botao.setGravity(Gravity.CENTER);
        GradientDrawable circulo = MainActivity.forma(MainActivity.DESTAQUE, dp(24));
        circulo.setStroke(dp(2), 0x66FFFFFF);
        botao.setBackground(circulo);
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

    private TextView texto(String s, int tamanho, int corTexto) {
        TextView t = new TextView(tema);
        t.setText(s);
        t.setTextSize(tamanho);
        t.setTextColor(corTexto);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private interface Acao { void mudar(boolean ligado); }

    private void chave(LinearLayout lista, String nome, boolean ligado, Acao acao) {
        Switch s = new Switch(tema);
        s.setText(nome);
        s.setTextSize(15);
        s.setTextColor(Color.WHITE);
        s.setChecked(ligado);
        s.setPadding(dp(14), dp(12), dp(14), dp(12));
        s.setBackground(MainActivity.forma(MainActivity.CARTAO, dp(12)));
        s.setOnCheckedChangeListener((v, valor) -> { acao.mudar(valor); atualizarHud(); });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(6);
        lista.addView(s, p);
    }

    private void bolinhas(LinearLayout lista) {
        LinearLayout linha = new LinearLayout(tema);
        View[] itens = new View[cores.length];
        Runnable pintar = () -> {
            for (int i = 0; i < itens.length; i++) {
                GradientDrawable g = MainActivity.forma(cores[i], dp(18));
                if (i == cor) g.setStroke(dp(4), MainActivity.DESTAQUE);
                itens[i].setBackground(g);
            }
        };
        for (int i = 0; i < cores.length; i++) {
            final int n = i;
            itens[i] = new View(tema);
            itens[i].setOnClickListener(v -> { cor = n; pintar.run(); mira.invalidate(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(36), dp(36));
            p.rightMargin = dp(12);
            linha.addView(itens[i], p);
        }
        pintar.run();
        lista.addView(linha);
    }

    private void alternarMenu() {
        if (menu != null) {
            wm.removeView(menu);
            menu = null;
            return;
        }
        LinearLayout lista = new LinearLayout(tema);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(dp(16), dp(12), dp(16), dp(16));

        LinearLayout topo = new LinearLayout(tema);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        topo.addView(texto("Meu Cliente", 20, Color.WHITE), new LinearLayout.LayoutParams(0, -2, 1));
        TextView fechar = texto("✕", 20, MainActivity.SUAVE);
        fechar.setPadding(dp(16), dp(6), dp(4), dp(6));
        fechar.setOnClickListener(v -> alternarMenu());
        topo.addView(fechar);
        lista.addView(topo);

        lista.addView(texto("MIRA", 12, MainActivity.SUAVE));
        chave(lista, "Mostrar mira", miraAtiva, v -> {
            miraAtiva = v;
            mira.setVisibility(v ? View.VISIBLE : View.GONE);
        });
        bolinhas(lista);
        lista.addView(texto("Tamanho", 14, Color.WHITE));
        SeekBar barra = new SeekBar(tema);
        barra.setMax(18);
        barra.setProgress(tamanho - 6);
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int valor, boolean doUsuario) {
                tamanho = valor + 6;
                mira.invalidate();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        lista.addView(barra);

        lista.addView(texto("NA TELA", 12, MainActivity.SUAVE));
        chave(lista, "Relógio", relogio, v -> relogio = v);
        chave(lista, "Bateria", bateria, v -> bateria = v);
        chave(lista, "Cronômetro", cronometro, v -> {
            cronometro = v;
            inicio = SystemClock.elapsedRealtime();
        });

        TextView sair = texto("Sair do cliente", 15, 0xFFFF6B7A);
        sair.setGravity(Gravity.CENTER);
        sair.setPadding(0, dp(12), 0, dp(12));
        sair.setBackground(MainActivity.forma(0x33FF6B7A, dp(12)));
        sair.setOnClickListener(v -> stopSelf());
        lista.addView(sair);

        ScrollView rolagem = new ScrollView(tema);
        rolagem.setBackground(MainActivity.forma(0xF20E0F16, dp(20)));
        rolagem.setClipToOutline(true);
        rolagem.addView(lista);
        menu = rolagem;
        WindowManager.LayoutParams p = params(Gravity.CENTER, true);
        p.width = dp(300);
        p.height = Math.min(dp(520), getResources().getDisplayMetrics().heightPixels - dp(48));
        wm.addView(menu, p);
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
        hud.setText(s.toString().trim());
        hud.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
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
