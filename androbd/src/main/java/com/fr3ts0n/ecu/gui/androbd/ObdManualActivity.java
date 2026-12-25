package com.fr3ts0n.ecu.gui.androbd;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.drawable.Drawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Offline PDF viewer for the embedded OBD-II technical faults manual.
 */
public class ObdManualActivity extends AppCompatActivity
{
    public static final String PDF_ASSET_NAME = "Manual_tecnico_OBDII_DC_Lab_con_QR.pdf";
    private static final String CACHE_SUBDIR = "manual";
    private static final int MAX_LIST_RENDER_WIDTH_PX = 1440;
    private static final int MAX_ZOOM_RENDER_WIDTH_PX = 2048;

    private final Object pdfLock = new Object();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService renderExecutor = Executors.newSingleThreadExecutor();

    private volatile boolean isClosed = false;
    private ParcelFileDescriptor fileDescriptor;
    private PdfRenderer pdfRenderer;
    private File cachedPdfFile;
    private int pageCount = 0;

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView errorView;
    private TextView statusView;
    private LruCache<Integer, Bitmap> pageCache;
    private int listRenderWidthPx;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState)
    {
        SettingsActivity.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_obd_manual);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null)
        {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle("Manual técnico OBD-II");
        }

        recyclerView = findViewById(R.id.manual_recycler);
        progressBar = findViewById(R.id.manual_progress);
        errorView = findViewById(R.id.manual_error);
        statusView = findViewById(R.id.manual_status);

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        listRenderWidthPx = Math.max(720, Math.min(Math.round(screenWidth * 1.4f), MAX_LIST_RENDER_WIDTH_PX));

        long maxMemoryBytes = Runtime.getRuntime().maxMemory();
        int cacheSizeBytes = (int) Math.min(maxMemoryBytes / 6L, 32L * 1024L * 1024L);
        pageCache = new LruCache<Integer, Bitmap>(Math.max(cacheSizeBytes, 8 * 1024 * 1024))
        {
            @Override
            protected int sizeOf(@NonNull Integer key, @NonNull Bitmap value)
            {
                return value.getByteCount();
            }
        };

        statusView.setText("Cargando manual...");
        loadPdfAsync();
    }

    private void loadPdfAsync()
    {
        renderExecutor.execute(() ->
        {
            try
            {
                File pdfFile = ensurePdfExtracted();
                ParcelFileDescriptor pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
                PdfRenderer renderer = new PdfRenderer(pfd);
                int count;
                synchronized (pdfLock)
                {
                    if (isClosed)
                    {
                        renderer.close();
                        pfd.close();
                        return;
                    }
                    cachedPdfFile = pdfFile;
                    fileDescriptor = pfd;
                    pdfRenderer = renderer;
                    count = renderer.getPageCount();
                    pageCount = count;
                }

                mainHandler.post(() ->
                {
                    if (isFinishing() || isDestroyed() || isClosed)
                    {
                        return;
                    }
                    progressBar.setVisibility(View.GONE);
                    errorView.setVisibility(View.GONE);
                    setupRecyclerView(count);
                    updateStatus(0);
                });
            }
            catch (Exception ex)
            {
                mainHandler.post(() ->
                {
                    if (isFinishing() || isDestroyed() || isClosed)
                    {
                        return;
                    }
                    progressBar.setVisibility(View.GONE);
                    errorView.setText("No se pudo abrir el manual técnico OBD-II.");
                    errorView.setVisibility(View.VISIBLE);
                    statusView.setText("Error al cargar PDF");
                });
            }
        });
    }

    private File ensurePdfExtracted() throws IOException
    {
        File manualDir = new File(getCacheDir(), CACHE_SUBDIR);
        if (!manualDir.exists() && !manualDir.mkdirs())
        {
            throw new IOException("Unable to create cache dir for manual");
        }

        File targetFile = new File(manualDir, PDF_ASSET_NAME);
        File tempFile = new File(manualDir, PDF_ASSET_NAME + ".tmp");

        try (InputStream in = getAssets().open(PDF_ASSET_NAME);
             FileOutputStream out = new FileOutputStream(tempFile))
        {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) != -1)
            {
                out.write(buffer, 0, read);
            }
            out.flush();
        }

        if (targetFile.exists() && !targetFile.delete())
        {
            // Continue and try rename or fallback to tempFile overwrite
        }
        if (!tempFile.renameTo(targetFile))
        {
            try (InputStream in = getAssets().open(PDF_ASSET_NAME);
                 FileOutputStream out = new FileOutputStream(targetFile))
            {
                byte[] buffer = new byte[16384];
                int read;
                while ((read = in.read(buffer)) != -1)
                {
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
            //noinspection ResultOfMethodCallIgnored
            tempFile.delete();
        }
        return targetFile;
    }

    private void setupRecyclerView(int count)
    {
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(new ManualPageAdapter(count));
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener()
        {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy)
            {
                int first = layoutManager.findFirstVisibleItemPosition();
                if (first != RecyclerView.NO_POSITION)
                {
                    updateStatus(first);
                }
            }
        });
    }

    private void updateStatus(int currentPageIndex)
    {
        if (pageCount <= 0)
        {
            return;
        }
        statusView.setText(String.format(
            Locale.getDefault(),
            "Página %d / %d  ·  Toca una página para ampliar",
            currentPageIndex + 1,
            pageCount
        ));
    }

    @Nullable
    private Bitmap renderPageBitmap(int pageIndex, int targetWidthPx)
    {
        synchronized (pdfLock)
        {
            if (isClosed || pdfRenderer == null || pageIndex < 0 || pageIndex >= pageCount)
            {
                return null;
            }
            PdfRenderer.Page page = null;
            try
            {
                page = pdfRenderer.openPage(pageIndex);
                int srcWidth = Math.max(1, page.getWidth());
                int srcHeight = Math.max(1, page.getHeight());
                int targetHeightPx = Math.max(1, Math.round(targetWidthPx * ((float) srcHeight / (float) srcWidth)));
                Bitmap bitmap = Bitmap.createBitmap(targetWidthPx, targetHeightPx, Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return bitmap;
            }
            catch (Throwable t)
            {
                return null;
            }
            finally
            {
                if (page != null)
                {
                    try
                    {
                        page.close();
                    }
                    catch (Throwable ignored)
                    {
                        // Ignore close errors
                    }
                }
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu)
    {
        getMenuInflater().inflate(R.menu.obd_manual_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item)
    {
        int id = item.getItemId();
        if (id == android.R.id.home)
        {
            finish();
            return true;
        }
        if (id == R.id.action_open_external_pdf)
        {
            openPdfExternally();
            return true;
        }
        if (id == R.id.action_share_pdf)
        {
            sharePdf();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Nullable
    private Uri getPdfContentUri()
    {
        File pdfFile;
        synchronized (pdfLock)
        {
            pdfFile = cachedPdfFile;
        }
        if (pdfFile == null || !pdfFile.exists())
        {
            Toast.makeText(this, "El manual todavía se está cargando.", Toast.LENGTH_SHORT).show();
            return null;
        }
        return FileProvider.getUriForFile(this, getPackageName() + ".provider", pdfFile);
    }

    private void openPdfExternally()
    {
        Uri uri = getPdfContentUri();
        if (uri == null)
        {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try
        {
            startActivity(intent);
        }
        catch (ActivityNotFoundException ex)
        {
            Toast.makeText(this, "No se encontró otra aplicación para abrir PDF.", Toast.LENGTH_LONG).show();
        }
    }

    private void sharePdf()
    {
        Uri uri = getPdfContentUri();
        if (uri == null)
        {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.setClipData(ClipData.newRawUri(PDF_ASSET_NAME, uri));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try
        {
            startActivity(Intent.createChooser(intent, "Compartir manual OBD-II"));
        }
        catch (ActivityNotFoundException ex)
        {
            Toast.makeText(this, "No se encontró una aplicación para compartir el PDF.", Toast.LENGTH_LONG).show();
        }
    }

    private void showZoomDialog(int pageIndex)
    {
        if (isFinishing() || isDestroyed() || isClosed)
        {
            return;
        }
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#111318"));

        ZoomPageImageView zoomView = new ZoomPageImageView(this);
        FrameLayout.LayoutParams imgParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        );
        root.addView(zoomView, imgParams);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor("#B8111318"));
        int padH = dpToPx(14);
        int padV = dpToPx(10);
        topBar.setPadding(padH, padV, padH, padV);

        TextView title = new TextView(this);
        title.setText(String.format(
            Locale.getDefault(),
            "Página %d / %d  ·  Pellizca o doble toque",
            pageIndex + 1,
            pageCount
        ));
        title.setTextColor(Color.WHITE);
        title.setTextSize(14f);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1f
        );
        topBar.addView(title, titleParams);

        TextView closeBtn = new TextView(this);
        closeBtn.setText("Cerrar");
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setTextSize(14f);
        closeBtn.setPadding(dpToPx(12), dpToPx(6), dpToPx(12), dpToPx(6));
        closeBtn.setBackgroundColor(Color.parseColor("#33FFFFFF"));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        topBar.addView(closeBtn);

        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        );
        root.addView(topBar, barParams);

        dialog.setContentView(root);

        Bitmap cached = pageCache.get(pageIndex);
        if (cached != null)
        {
            zoomView.setImageBitmap(cached);
        }

        dialog.show();

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int highResWidth = Math.max(1200, Math.min(screenWidth * 2, MAX_ZOOM_RENDER_WIDTH_PX));
        renderExecutor.execute(() ->
        {
            Bitmap highRes = renderPageBitmap(pageIndex, highResWidth);
            if (highRes != null)
            {
                mainHandler.post(() ->
                {
                    if (dialog.isShowing() && !isFinishing() && !isDestroyed() && !isClosed)
                    {
                        zoomView.setImageBitmap(highRes);
                    }
                });
            }
        });
    }

    private int dpToPx(int dp)
    {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy()
    {
        isClosed = true;
        renderExecutor.shutdownNow();
        synchronized (pdfLock)
        {
            if (pdfRenderer != null)
            {
                try
                {
                    pdfRenderer.close();
                }
                catch (Throwable ignored)
                {
                    // Ignore close errors
                }
                pdfRenderer = null;
            }
            if (fileDescriptor != null)
            {
                try
                {
                    fileDescriptor.close();
                }
                catch (Throwable ignored)
                {
                    // Ignore close errors
                }
                fileDescriptor = null;
            }
        }
        if (pageCache != null)
        {
            pageCache.evictAll();
        }
        super.onDestroy();
    }

    private final class ManualPageAdapter extends RecyclerView.Adapter<ManualPageViewHolder>
    {
        private final int count;

        ManualPageAdapter(int count)
        {
            this.count = count;
        }

        @NonNull
        @Override
        public ManualPageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType)
        {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_manual_page, parent, false);
            return new ManualPageViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ManualPageViewHolder holder, int position)
        {
            holder.boundPageIndex = position;
            holder.pageNumberView.setText(String.format(
                Locale.getDefault(),
                "Página %d / %d",
                position + 1,
                count
            ));
            holder.pageImageView.setContentDescription(String.format(
                Locale.getDefault(),
                "Página %d de %d del manual técnico OBD-II",
                position + 1,
                count
            ));
            holder.pageImageView.setOnClickListener(v -> showZoomDialog(position));

            Bitmap cached = pageCache.get(position);
            if (cached != null)
            {
                holder.pageImageView.setImageBitmap(cached);
                return;
            }

            holder.pageImageView.setImageDrawable(null);
            renderExecutor.execute(() ->
            {
                Bitmap rendered = renderPageBitmap(position, listRenderWidthPx);
                if (rendered != null)
                {
                    pageCache.put(position, rendered);
                    mainHandler.post(() ->
                    {
                        if (!isClosed && holder.boundPageIndex == position)
                        {
                            holder.pageImageView.setImageBitmap(rendered);
                        }
                    });
                }
            });
        }

        @Override
        public int getItemCount()
        {
            return count;
        }
    }

    private static final class ManualPageViewHolder extends RecyclerView.ViewHolder
    {
        final ImageView pageImageView;
        final TextView pageNumberView;
        int boundPageIndex = RecyclerView.NO_POSITION;

        ManualPageViewHolder(@NonNull View itemView)
        {
            super(itemView);
            pageImageView = itemView.findViewById(R.id.manual_page_image);
            pageNumberView = itemView.findViewById(R.id.manual_page_number);
        }
    }

    /**
     * Lightweight pinch-to-zoom, double-tap zoom, and pan ImageView for fullscreen page inspection.
     */
    private static final class ZoomPageImageView extends AppCompatImageView
    {
        private static final float MIN_SCALE = 1.0f;
        private static final float MAX_SCALE = 4.0f;
        private static final float DOUBLE_TAP_SCALE = 2.5f;

        private final Matrix drawMatrix = new Matrix();
        private final float[] matrixValues = new float[9];
        private final PointF lastTouch = new PointF();
        private final ScaleGestureDetector scaleDetector;
        private final GestureDetector gestureDetector;

        private float baseScale = 1.0f;
        private float currentScale = 1.0f;
        private boolean isDragging = false;

        ZoomPageImageView(Context context)
        {
            super(context);
            setScaleType(ScaleType.MATRIX);

            scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener()
            {
                @Override
                public boolean onScale(@NonNull ScaleGestureDetector detector)
                {
                    float factor = detector.getScaleFactor();
                    float targetScale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, currentScale * factor));
                    float appliedFactor = targetScale / currentScale;
                    currentScale = targetScale;
                    drawMatrix.postScale(appliedFactor, appliedFactor, detector.getFocusX(), detector.getFocusY());
                    clampTranslation();
                    setImageMatrix(drawMatrix);
                    return true;
                }
            });

            gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener()
            {
                @Override
                public boolean onDoubleTap(@NonNull MotionEvent e)
                {
                    if (currentScale > 1.2f)
                    {
                        resetToFit();
                    }
                    else
                    {
                        float appliedFactor = DOUBLE_TAP_SCALE / currentScale;
                        currentScale = DOUBLE_TAP_SCALE;
                        drawMatrix.postScale(appliedFactor, appliedFactor, e.getX(), e.getY());
                        clampTranslation();
                        setImageMatrix(drawMatrix);
                    }
                    return true;
                }
            });
        }

        @Override
        public void setImageBitmap(Bitmap bm)
        {
            super.setImageBitmap(bm);
            post(this::resetToFit);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh)
        {
            super.onSizeChanged(w, h, oldw, oldh);
            resetToFit();
        }

        private void resetToFit()
        {
            Drawable d = getDrawable();
            int viewW = getWidth();
            int viewH = getHeight();
            if (d == null || viewW <= 0 || viewH <= 0)
            {
                return;
            }
            int imgW = d.getIntrinsicWidth();
            int imgH = d.getIntrinsicHeight();
            if (imgW <= 0 || imgH <= 0)
            {
                return;
            }
            float scaleX = (float) viewW / (float) imgW;
            float scaleY = (float) viewH / (float) imgH;
            baseScale = Math.min(scaleX, scaleY);
            currentScale = MIN_SCALE;

            drawMatrix.reset();
            drawMatrix.postScale(baseScale, baseScale);
            float dx = (viewW - imgW * baseScale) * 0.5f;
            float dy = (viewH - imgH * baseScale) * 0.5f;
            drawMatrix.postTranslate(dx, dy);
            setImageMatrix(drawMatrix);
        }

        private void clampTranslation()
        {
            Drawable d = getDrawable();
            if (d == null)
            {
                return;
            }
            drawMatrix.getValues(matrixValues);
            float transX = matrixValues[Matrix.MTRANS_X];
            float transY = matrixValues[Matrix.MTRANS_Y];
            float scaleX = matrixValues[Matrix.MSCALE_X];
            float scaleY = matrixValues[Matrix.MSCALE_Y];

            float contentW = d.getIntrinsicWidth() * scaleX;
            float contentH = d.getIntrinsicHeight() * scaleY;
            int viewW = getWidth();
            int viewH = getHeight();

            float dx = 0f;
            if (contentW <= viewW)
            {
                dx = (viewW - contentW) * 0.5f - transX;
            }
            else if (transX > 0f)
            {
                dx = -transX;
            }
            else if (transX + contentW < viewW)
            {
                dx = viewW - (transX + contentW);
            }

            float dy = 0f;
            if (contentH <= viewH)
            {
                dy = (viewH - contentH) * 0.5f - transY;
            }
            else if (transY > 0f)
            {
                dy = -transY;
            }
            else if (transY + contentH < viewH)
            {
                dy = viewH - (transY + contentH);
            }

            drawMatrix.postTranslate(dx, dy);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event)
        {
            scaleDetector.onTouchEvent(event);
            gestureDetector.onTouchEvent(event);

            switch (event.getActionMasked())
            {
                case MotionEvent.ACTION_DOWN:
                    lastTouch.set(event.getX(), event.getY());
                    isDragging = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (isDragging && !scaleDetector.isInProgress() && currentScale > 1.01f)
                    {
                        float dx = event.getX() - lastTouch.x;
                        float dy = event.getY() - lastTouch.y;
                        drawMatrix.postTranslate(dx, dy);
                        clampTranslation();
                        setImageMatrix(drawMatrix);
                    }
                    lastTouch.set(event.getX(), event.getY());
                    break;
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDragging = false;
                    break;
                default:
                    break;
            }
            return true;
        }
    }
}
