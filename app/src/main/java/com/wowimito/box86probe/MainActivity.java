package com.wowimito.box86probe;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TextView status;
    private TextView output;
    private Button runButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("Box86 · Diagnóstico ARM32");
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title);

        TextView explanation = new TextView(this);
        explanation.setText("Esta prueba intenta iniciar Box86 sin ejecutar todavía Wine ni el juego. No requiere Termux.");
        explanation.setTextSize(15);
        explanation.setPadding(0, 16, 0, 16);
        root.addView(explanation);

        status = new TextView(this);
        status.setText("Preparado. Pulsa el botón para iniciar la prueba.");
        status.setTextSize(16);
        root.addView(status);

        runButton = new Button(this);
        runButton.setText("Probar inicio de Box86");
        runButton.setOnClickListener(v -> runProbe());
        root.addView(runButton);

        TextView logTitle = new TextView(this);
        logTitle.setText("Resultado y registro");
        logTitle.setTextSize(18);
        logTitle.setPadding(0, 20, 0, 8);
        root.addView(logTitle);

        output = new TextView(this);
        output.setTextSize(13);
        output.setTextIsSelectable(true);
        output.setText("Aún no se ha ejecutado la prueba.");

        ScrollView scroll = new ScrollView(this);
        scroll.addView(output);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
    }

    private void runProbe() {
        runButton.setEnabled(false);
        status.setText("Ejecutando Box86…");
        output.setText("Iniciando proceso nativo…");

        executor.execute(() -> {
            StringBuilder report = new StringBuilder();
            String finalStatus;
            File binary = new File(getApplicationInfo().nativeLibraryDir, "libbox86.so");
            File logFile = new File(getFilesDir(), "box86-startup.log");

            report.append("ABI del proceso: ")
                    .append(android.os.Process.is64Bit() ? "64 bits" : "32 bits").append('\n');
            report.append("Ejecutable: ").append(binary.getAbsolutePath()).append('\n');
            report.append("Existe: ").append(binary.isFile()).append('\n');
            report.append("Permiso de ejecución: ").append(binary.canExecute()).append('\n');

            try {
                if (!binary.isFile()) {
                    throw new IOException("No se encontró libbox86.so en el directorio nativo de la aplicación.");
                }
                if (logFile.exists() && !logFile.delete()) {
                    report.append("Aviso: no se pudo borrar el registro anterior.\n");
                }

                ProcessBuilder builder = new ProcessBuilder(binary.getAbsolutePath());
                builder.directory(getFilesDir());
                builder.redirectErrorStream(true);
                builder.redirectOutput(logFile);
                builder.environment().put("HOME", getFilesDir().getAbsolutePath());
                builder.environment().put("TMPDIR", getCacheDir().getAbsolutePath());

                long startedAt = System.currentTimeMillis();
                Process process = builder.start();
                report.append("\nProcessBuilder.start(): correcto\n");
                report.append("PID: ").append(process.pid()).append('\n');

                boolean finished = process.waitFor(15, TimeUnit.SECONDS);
                if (finished) {
                    report.append("Código de salida: ").append(process.exitValue()).append('\n');
                    finalStatus = "Box86 se inició y terminó. Revisa el registro.";
                } else {
                    process.destroy();
                    if (!process.waitFor(2, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                    }
                    report.append("Tiempo agotado: el proceso no terminó en 15 segundos.\n");
                    finalStatus = "Box86 pudo iniciarse, pero excedió el tiempo de prueba.";
                }
                report.append("Duración: ").append(System.currentTimeMillis() - startedAt).append(" ms\n");

                if (logFile.isFile()) {
                    String text = new String(Files.readAllBytes(logFile.toPath()), StandardCharsets.UTF_8);
                    report.append("\n--- SALIDA DE BOX86 ---\n");
                    report.append(text.isEmpty() ? "(sin salida estándar)\n" : text);
                } else {
                    report.append("\nNo se generó archivo de salida.\n");
                }
            } catch (Exception error) {
                report.append("\nERROR AL INICIAR BOX86\n");
                report.append(error.getClass().getSimpleName())
                        .append(": ").append(error.getMessage()).append('\n');
                finalStatus = "No se pudo iniciar Box86. Revisa el error.";
            }

            final String result = report.toString();
            final String headline = finalStatus;
            runOnUiThread(() -> {
                status.setText(headline);
                output.setText(result);
                runButton.setEnabled(true);
            });
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
