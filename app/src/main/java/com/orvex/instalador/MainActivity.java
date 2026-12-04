package com.orvex.instalador;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(7, 17, 31);
    private static final int PANEL = Color.rgb(13, 29, 48);
    private static final int CYAN = Color.rgb(22, 224, 194);
    private static final String PREFS = "orvex_installer";
    private static final String BASE_URL = "https://orvex.serviapps.duckdns.org";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private EditText licenseInput;
    private Button activateButton;
    private TextView statusView;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        boolean activated = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getBoolean("activated", false);
        if (activated) {
            showActivatedState();
        }
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(34), dp(24), dp(28));
        root.setBackgroundColor(BG);
        scroll.addView(root);

        TextView brand = text("ORVEX", 34, CYAN, true);
        brand.setLetterSpacing(0.18f);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand, matchWrap());

        TextView title = text("INSTALADOR", 20, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = text("ACTIVACIÓN SEGURA DEL DISPOSITIVO", 11,
                Color.rgb(151, 177, 197), true);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = matchWrap();
        subParams.topMargin = dp(8);
        root.addView(subtitle, subParams);

        View line = new View(this);
        line.setBackgroundColor(CYAN);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(dp(54), dp(3));
        lineParams.topMargin = dp(24);
        lineParams.bottomMargin = dp(26);
        root.addView(line, lineParams);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(22), dp(20), dp(22));
        panel.setBackgroundColor(PANEL);
        root.addView(panel, matchWrap());

        TextView prompt = text("Introduce tu código de licencia", 18, Color.WHITE, true);
        panel.addView(prompt, matchWrap());

        TextView detail = text("La licencia se vinculará permanentemente a este dispositivo al activarse.",
                13, Color.rgb(174, 194, 210), false);
        LinearLayout.LayoutParams detailParams = matchWrap();
        detailParams.topMargin = dp(9);
        panel.addView(detail, detailParams);

        licenseInput = new EditText(this);
        licenseInput.setSingleLine(true);
        licenseInput.setHint("000000");
        licenseInput.setHintTextColor(Color.rgb(105, 130, 150));
        licenseInput.setTextColor(Color.WHITE);
        licenseInput.setTextSize(24);
        licenseInput.setLetterSpacing(0.20f);
        licenseInput.setGravity(Gravity.CENTER);
        licenseInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        licenseInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        licenseInput.setPadding(dp(12), dp(13), dp(12), dp(13));
        licenseInput.setBackgroundTintList(android.content.res.ColorStateList.valueOf(CYAN));
        LinearLayout.LayoutParams inputParams = matchWrap();
        inputParams.topMargin = dp(24);
        panel.addView(licenseInput, inputParams);

        activateButton = new Button(this);
        activateButton.setText("ACTIVAR LICENCIA");
        activateButton.setTextColor(BG);
        activateButton.setTextSize(14);
        activateButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        activateButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(CYAN));
        LinearLayout.LayoutParams buttonParams = matchWrap();
        buttonParams.topMargin = dp(18);
        panel.addView(activateButton, buttonParams);
        activateButton.setOnClickListener(v -> startActivation());

        statusView = text("Conexión protegida mediante HTTPS.", 13,
                Color.rgb(174, 194, 210), false);
        statusView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(22);
        root.addView(statusView, statusParams);

        TextView footer = text("INSTALADOR ORVEX · VERSIÓN 1.0.0", 10,
                Color.rgb(91, 119, 143), true);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = matchWrap();
        footerParams.topMargin = dp(32);
        root.addView(footer, footerParams);

        setContentView(scroll);
    }

    private void startActivation() {
        String code = licenseInput.getText().toString().trim();
        if (!code.matches("[0-9]{6}")) {
            setStatus("El código debe contener exactamente seis dígitos.", true);
            return;
        }
        hideKeyboard();
        setBusy(true);
        setStatus("Conectando con el servidor ORVEX…", false);

        executor.execute(() -> {
            try {
                String publicPem = DeviceKey.getPublicKeyPem(this);
                JSONObject challengeRequest = new JSONObject();
                challengeRequest.put("code", code);
                challengeRequest.put("public_key_pem", publicPem);

                JSONObject challengeResponse = ApiClient.post(
                        BASE_URL + "/api/activation/challenge", challengeRequest);
                String challengeId = challengeResponse.getString("challenge_id");
                String challengeB64 = challengeResponse.getString("challenge");

                byte[] nonce = android.util.Base64.decode(challengeB64, android.util.Base64.DEFAULT);
                byte[] message = ("ORVEX-ACTIVATION:" + challengeId + ":")
                        .getBytes(StandardCharsets.US_ASCII);
                byte[] signedMessage = new byte[message.length + nonce.length];
                System.arraycopy(message, 0, signedMessage, 0, message.length);
                System.arraycopy(nonce, 0, signedMessage, message.length, nonce.length);

                String signatureB64 = DeviceKey.sign(this, signedMessage);

                JSONObject completeRequest = new JSONObject();
                completeRequest.put("challenge_id", challengeId);
                completeRequest.put("code", code);
                completeRequest.put("public_key_pem", publicPem);
                completeRequest.put("challenge", challengeB64);
                completeRequest.put("signature", signatureB64);

                JSONObject completeResponse = ApiClient.post(
                        BASE_URL + "/api/activation/complete", completeRequest);

                if (!completeResponse.optBoolean("activated", false)) {
                    throw new Exception("El servidor no confirmó la activación.");
                }

                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("activated", true)
                        .putString("fingerprint", completeResponse.optString("fingerprint", ""))
                        .putLong("device_id", completeResponse.optLong("device_id", -1))
                        .apply();

                runOnUiThread(() -> {
                    setBusy(false);
                    showActivatedState();
                });
            } catch (Exception e) {
                String message = safeMessage(e);
                runOnUiThread(() -> {
                    setBusy(false);
                    setStatus(message, true);
                });
            }
        });
    }

    private void showActivatedState() {
        licenseInput.setVisibility(View.GONE);
        activateButton.setVisibility(View.GONE);
        statusView.setText("LICENCIA ACTIVADA\n\nEste dispositivo quedó vinculado correctamente.\n\nLa descarga e instalación autorizada de ORVEX se habilitará al completar el servicio de tokens temporales del servidor.");
        statusView.setTextColor(CYAN);
    }

    private void setBusy(boolean busy) {
        activateButton.setEnabled(!busy);
        activateButton.setText(busy ? "VERIFICANDO…" : "ACTIVAR LICENCIA");
        licenseInput.setEnabled(!busy);
    }

    private void setStatus(String message, boolean error) {
        statusView.setText(message);
        statusView.setTextColor(error ? Color.rgb(255, 132, 132) : Color.rgb(174, 194, 210));
    }

    private String safeMessage(Exception e) {
        String m = e.getMessage();
        if (m == null || m.trim().isEmpty()) return "No se pudo completar la activación. Inténtalo más tarde.";
        if (m.contains("HTTP 400") || m.contains("HTTP 401") || m.contains("HTTP 403") || m.contains("HTTP 429")) {
            return "El servidor rechazó la activación. Verifica la licencia o inténtalo más tarde.";
        }
        if (m.contains("UnknownHost") || m.contains("ConnectException") || m.contains("timeout")) {
            return "No se pudo conectar con ORVEX. Comprueba tu conexión a Internet.";
        }
        return m.length() > 180 ? m.substring(0, 180) : m;
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(licenseInput.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
