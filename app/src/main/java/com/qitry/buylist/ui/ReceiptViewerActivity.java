package com.qitry.buylist.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.qitry.buylist.R;
import com.qitry.buylist.data.Receipt;
import com.qitry.buylist.data.Repository;
import com.qitry.buylist.util.AppExecutors;
import com.qitry.buylist.util.ImageLoader;
import com.qitry.buylist.util.ReceiptStorage;

import java.io.File;

public class ReceiptViewerActivity extends AppCompatActivity {

    private Repository repo;
    private Receipt receipt;
    private ImageView ivFull;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt_viewer);

        repo = new Repository(this);
        ivFull = findViewById(R.id.ivFull);
        progress = findViewById(R.id.progress);

        long receiptId = getIntent().getLongExtra(ListDetailActivity.EXTRA_RECEIPT_ID, -1);
        if (receiptId < 0) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());

        AppExecutors.disk(() -> {
            Receipt found = repo.getReceipt(receiptId);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (found == null) {
                    Toast.makeText(this, R.string.receipt_load_failed,
                            Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                receipt = found;
                File f = ReceiptStorage.getFile(this, receipt.fileName);
                if (f == null) {
                    Toast.makeText(this, R.string.receipt_load_failed,
                            Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                loadFull(f);
            });
        });
    }

    private void loadFull(File f) {
        AppExecutors.image(() -> {
            // 采样到屏幕对角线级别，兼顾清晰度与内存
            int max = (int) (Math.max(
                    getResources().getDisplayMetrics().widthPixels,
                    getResources().getDisplayMetrics().heightPixels) * 1.5f);
            Bitmap bmp = ImageLoader.decodeSampled(f, max);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                progress.setVisibility(View.GONE);
                if (bmp != null) {
                    ivFull.setImageBitmap(bmp);
                } else {
                    Toast.makeText(this, R.string.receipt_load_failed,
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void confirmDelete() {
        Dialogs.confirm(this, R.string.delete_receipt, R.string.delete_receipt_msg, () ->
                AppExecutors.disk(() -> {
                    String fileName = repo.deleteReceipt(receipt.id);
                    if (fileName != null) {
                        ReceiptStorage.delete(getApplicationContext(), fileName);
                    }
                    AppExecutors.main(this::finish);
                }));
    }
}
