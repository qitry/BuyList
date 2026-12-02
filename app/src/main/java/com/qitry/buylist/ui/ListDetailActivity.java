package com.qitry.buylist.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.qitry.buylist.R;
import com.qitry.buylist.data.Receipt;
import com.qitry.buylist.data.Repository;
import com.qitry.buylist.data.ShopItem;
import com.qitry.buylist.data.ShopList;
import com.qitry.buylist.data.Status;
import com.qitry.buylist.util.AppExecutors;
import com.qitry.buylist.util.ImageLoader;
import com.qitry.buylist.util.ReceiptStorage;

import java.util.ArrayList;
import java.util.List;

public class ListDetailActivity extends AppCompatActivity {

    public static final String EXTRA_RECEIPT_ID = "receipt_id";

    private Repository repo;
    private long listId = -1;
    private ShopList list;

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvBadge;
    private TextView tvProgress;
    private TextView tvNote;
    private TextView tvReason;
    private View statusActions;
    private View btnMarkDone;
    private View btnMarkAbandoned;
    private View btnRestoreList;
    private View tvEmptyItems;
    private View tvEmptyReceipts;
    private TextView tvReceiptSummary;

    private ItemAdapter itemAdapter;
    private ReceiptAdapter receiptAdapter;

    private final ActivityResultLauncher<String[]> pickImages =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    importReceipts(uris);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_detail);

        repo = new Repository(this);
        listId = getIntent().getLongExtra(MainActivity.EXTRA_LIST_ID, -1);
        if (listId < 0) {
            finish();
            return;
        }

        bindViews();
        setupLists();
        setupActions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void bindViews() {
        tvTitle = findViewById(R.id.tvTitle);
        tvSubtitle = findViewById(R.id.tvSubtitle);
        tvBadge = findViewById(R.id.tvStatusBadge);
        tvProgress = findViewById(R.id.tvProgress);
        tvNote = findViewById(R.id.tvNote);
        tvReason = findViewById(R.id.tvReason);
        statusActions = findViewById(R.id.statusActions);
        btnMarkDone = findViewById(R.id.btnMarkDone);
        btnMarkAbandoned = findViewById(R.id.btnMarkAbandoned);
        btnRestoreList = findViewById(R.id.btnRestoreList);
        tvEmptyItems = findViewById(R.id.tvEmptyItems);
        tvEmptyReceipts = findViewById(R.id.tvEmptyReceipts);
        tvReceiptSummary = findViewById(R.id.tvReceiptSummary);
    }

    private void setupLists() {
        itemAdapter = new ItemAdapter();
        RecyclerView items = findViewById(R.id.recyclerItems);
        items.setLayoutManager(new LinearLayoutManager(this));
        items.setAdapter(itemAdapter);

        receiptAdapter = new ReceiptAdapter();
        RecyclerView receipts = findViewById(R.id.recyclerReceipts);
        receipts.setLayoutManager(new GridLayoutManager(this, 3));
        receipts.setAdapter(receiptAdapter);
    }

    private void setupActions() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnMore).setOnClickListener(v -> showListMenu());
        findViewById(R.id.btnAddItem).setOnClickListener(v -> showAddItemDialog());
        findViewById(R.id.btnAddReceipt).setOnClickListener(v ->
                pickImages.launch(new String[]{"image/*"}));
        btnMarkDone.setOnClickListener(v -> askListStatus(Status.DONE));
        btnMarkAbandoned.setOnClickListener(v -> askListStatus(Status.ABANDONED));
        btnRestoreList.setOnClickListener(v -> applyListStatus(Status.ACTIVE, ""));
    }

    // ------------------------------------------------------------------
    // 数据加载
    // ------------------------------------------------------------------

    private void reload() {
        AppExecutors.disk(() -> {
            ShopList l = repo.getList(listId);
            List<ShopItem> items = repo.getItems(listId);
            List<Receipt> receipts = repo.getReceipts(listId);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (l == null) {
                    finish();
                    return;
                }
                list = l;
                renderHeader(items);
                itemAdapter.submit(items);
                receiptAdapter.submit(receipts);
                tvEmptyItems.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                tvEmptyReceipts.setVisibility(receipts.isEmpty() ? View.VISIBLE : View.GONE);
                tvReceiptSummary.setText(receipts.isEmpty()
                        ? ""
                        : getString(R.string.receipts_count_short, receipts.size()));
            });
        });
    }

    private void renderHeader(List<ShopItem> items) {
        tvTitle.setText(list.title);
        tvTitle.setAlpha(StatusUi.nameAlpha(list.status));
        tvSubtitle.setText(getString(R.string.list_updated,
                com.qitry.buylist.util.DateUtils.format(list.updatedAt)));
        StatusUi.apply(this, tvBadge, list.status, true);

        int done = 0;
        for (ShopItem i : items) {
            if (Status.isDone(i.status)) {
                done++;
            }
        }
        tvProgress.setText(getString(R.string.list_progress, done, items.size()));

        if (list.note == null || list.note.isEmpty()) {
            tvNote.setVisibility(View.GONE);
        } else {
            tvNote.setVisibility(View.VISIBLE);
            tvNote.setText(list.note);
        }
        if (list.statusReason == null || list.statusReason.isEmpty()) {
            tvReason.setVisibility(View.GONE);
        } else {
            tvReason.setVisibility(View.VISIBLE);
            tvReason.setText(getString(R.string.reason_display, list.statusReason));
        }

        boolean active = Status.isActive(list.status);
        statusActions.setVisibility(active ? View.VISIBLE : View.GONE);
        btnRestoreList.setVisibility(active ? View.GONE : View.VISIBLE);
    }

    private void runWrite(Runnable write) {
        AppExecutors.disk(() -> {
            write.run();
            AppExecutors.main(this::reload);
        });
    }

    // ------------------------------------------------------------------
    // 清单操作
    // ------------------------------------------------------------------

    private void showListMenu() {
        if (list == null) {
            return;
        }
        String[] labels = {
                getString(R.string.menu_edit_list),
                getString(R.string.menu_delete_list)
        };
        new AlertDialog.Builder(this)
                .setTitle(list.title)
                .setItems(labels, (d, which) -> {
                    if (which == 0) {
                        Dialogs.editList(this, list, (title, note) ->
                                runWrite(() -> repo.updateList(listId, title, note)));
                    } else {
                        deleteThisList();
                    }
                })
                .show();
    }

    private void askListStatus(String target) {
        if (list == null) {
            return;
        }
        Dialogs.status(this, true, target, list.statusReason,
                reason -> applyListStatus(target, reason));
    }

    private void applyListStatus(String status, String reason) {
        runWrite(() -> repo.updateListStatus(listId, status, reason));
    }

    private void deleteThisList() {
        Dialogs.confirm(this, R.string.dialog_delete_list, R.string.delete_list_msg, true, () ->
                AppExecutors.disk(() -> {
                    List<String> files = repo.deleteList(listId);
                    for (String f : files) {
                        ReceiptStorage.delete(getApplicationContext(), f);
                    }
                    AppExecutors.main(this::finish);
                }));
    }

    // ------------------------------------------------------------------
    // 物品操作
    // ------------------------------------------------------------------

    private void showAddItemDialog() {
        Dialogs.editItem(this, null, (name, qty, note) ->
                runWrite(() -> repo.insertItem(listId, name, qty, note)));
    }

    private void showItemActions(ShopItem item) {
        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.edit));
        labels.add(getString(R.string.menu_mark_done));
        labels.add(getString(R.string.menu_mark_abandoned));
        int restoreIndex = -1;
        if (!Status.isPending(item.status)) {
            restoreIndex = labels.size();
            labels.add(getString(R.string.restore_item));
        }
        labels.add(getString(R.string.delete));
        final int deleteIndex = labels.size() - 1;
        final int restore = restoreIndex;

        new AlertDialog.Builder(this)
                .setTitle(item.name)
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    if (which == 0) {
                        Dialogs.editItem(this, item, (name, qty, note) ->
                                runWrite(() -> repo.updateItem(item.id, name, qty, note)));
                    } else if (which == 1) {
                        askItemStatus(item, Status.DONE);
                    } else if (which == 2) {
                        askItemStatus(item, Status.ABANDONED);
                    } else if (which == restore) {
                        runWrite(() -> repo.updateItemStatus(item.id, Status.PENDING, ""));
                    } else if (which == deleteIndex) {
                        Dialogs.confirm(this, R.string.dialog_delete_item,
                                R.string.delete_item_msg, true,
                                () -> runWrite(() -> repo.deleteItem(item.id)));
                    }
                })
                .show();
    }

    private void askItemStatus(ShopItem item, String target) {
        Dialogs.status(this, false, target, item.statusReason, reason ->
                runWrite(() -> repo.updateItemStatus(item.id, target, reason)));
    }

    private void toggleItemDone(ShopItem item) {
        String next = Status.isDone(item.status) ? Status.PENDING : Status.DONE;
        runWrite(() -> repo.updateItemStatus(item.id, next, ""));
    }

    // ------------------------------------------------------------------
    // 截图操作
    // ------------------------------------------------------------------

    private void importReceipts(List<Uri> uris) {
        AppExecutors.disk(() -> {
            List<String> saved = new ArrayList<>();
            boolean anyFailed = false;
            for (Uri uri : uris) {
                // 持久化读权限，避免后续访问失效
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                }
                String name = ReceiptStorage.copyFromUri(getApplicationContext(), uri);
                if (name != null) {
                    saved.add(name);
                } else {
                    anyFailed = true;
                }
            }
            if (!saved.isEmpty()) {
                repo.insertReceipts(listId, saved);
            }
            boolean failed = anyFailed;
            int count = saved.size();
            AppExecutors.main(() -> {
                if (count > 0) {
                    Toast.makeText(this, getString(R.string.receipt_saved, count),
                            Toast.LENGTH_SHORT).show();
                }
                if (failed) {
                    Toast.makeText(this, R.string.receipt_failed, Toast.LENGTH_SHORT).show();
                }
                reload();
            });
        });
    }

    private void removeReceipt(Receipt receipt) {
        Dialogs.confirm(this, R.string.delete_receipt, R.string.delete_receipt_msg, true, () ->
                AppExecutors.disk(() -> {
                    String fileName = repo.deleteReceipt(receipt.id);
                    if (fileName != null) {
                        ReceiptStorage.delete(getApplicationContext(), fileName);
                    }
                    AppExecutors.main(this::reload);
                }));
    }

    private void openReceipt(Receipt receipt) {
        Intent i = new Intent(this, ReceiptViewerActivity.class);
        i.putExtra(EXTRA_RECEIPT_ID, receipt.id);
        startActivity(i);
    }

    // ------------------------------------------------------------------
    // Adapters
    // ------------------------------------------------------------------

    private class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.VH> {

        private final List<ShopItem> data = new ArrayList<>();

        void submit(List<ShopItem> next) {
            data.clear();
            data.addAll(next);
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_shop_item, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            ShopItem item = data.get(position);
            h.tvName.setText(item.name);
            h.tvName.setAlpha(StatusUi.nameAlpha(item.status));
            h.tvName.setPaintFlags(h.tvName.getPaintFlags()
                    & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                    | (Status.isAbandoned(item.status)
                    ? android.graphics.Paint.STRIKE_THRU_TEXT_FLAG : 0));

            if (item.quantity == null || item.quantity.isEmpty()) {
                h.tvQuantity.setVisibility(View.GONE);
            } else {
                h.tvQuantity.setVisibility(View.VISIBLE);
                h.tvQuantity.setText(item.quantity);
            }

            if (item.note == null || item.note.isEmpty()) {
                h.tvNote.setVisibility(View.GONE);
            } else {
                h.tvNote.setVisibility(View.VISIBLE);
                h.tvNote.setText(item.note);
            }

            if (item.statusReason == null || item.statusReason.isEmpty()) {
                h.tvReason.setVisibility(View.GONE);
            } else {
                h.tvReason.setVisibility(View.VISIBLE);
                h.tvReason.setText(getString(R.string.reason_display, item.statusReason));
            }

            StatusUi.apply(ListDetailActivity.this, h.tvBadge, item.status, false);
            boolean done = Status.isDone(item.status);
            h.checkboxVisual.setBackgroundResource(done
                    ? R.drawable.bg_checkbox_checked : R.drawable.bg_checkbox);
            h.ivCheck.setVisibility(done ? View.VISIBLE : View.GONE);

            h.btnToggleDone.setOnClickListener(v -> toggleItemDone(item));
            h.btnMore.setOnClickListener(v -> showItemActions(item));
            h.itemView.setOnClickListener(v -> showItemActions(item));
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvName;
            final TextView tvQuantity;
            final TextView tvNote;
            final TextView tvReason;
            final TextView tvBadge;
            final ImageView ivCheck;
            final View btnToggleDone;
            final View checkboxVisual;
            final ImageButton btnMore;

            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvQuantity = v.findViewById(R.id.tvQuantity);
                tvNote = v.findViewById(R.id.tvNote);
                tvReason = v.findViewById(R.id.tvReason);
                tvBadge = v.findViewById(R.id.tvStatusBadge);
                ivCheck = v.findViewById(R.id.ivCheck);
                btnToggleDone = v.findViewById(R.id.btnToggleDone);
                checkboxVisual = v.findViewById(R.id.checkboxVisual);
                btnMore = v.findViewById(R.id.btnItemMore);
            }
        }
    }

    private class ReceiptAdapter extends RecyclerView.Adapter<ReceiptAdapter.VH> {

        private final List<Receipt> data = new ArrayList<>();

        void submit(List<Receipt> next) {
            data.clear();
            data.addAll(next);
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_receipt, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            Receipt r = data.get(position);
            ImageLoader.load(ReceiptStorage.getFile(ListDetailActivity.this, r.fileName),
                    h.iv, 256);
            h.iv.setOnClickListener(v -> openReceipt(r));
            h.btnRemove.setOnClickListener(v -> removeReceipt(r));
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ImageView iv;
            final View btnRemove;

            VH(View v) {
                super(v);
                iv = v.findViewById(R.id.ivReceipt);
                btnRemove = v.findViewById(R.id.btnRemoveReceipt);
            }
        }
    }
}
