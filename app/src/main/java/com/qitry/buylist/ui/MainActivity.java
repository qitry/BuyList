package com.qitry.buylist.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.qitry.buylist.R;
import com.qitry.buylist.data.Repository;
import com.qitry.buylist.data.ShopList;
import com.qitry.buylist.data.Status;
import com.qitry.buylist.util.AppExecutors;
import com.qitry.buylist.util.DateUtils;
import com.qitry.buylist.util.ReceiptStorage;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_LIST_ID = "list_id";

    private Repository repo;
    private LinearLayout filterContainer;
    private RecyclerView recycler;
    private View emptyView;
    private ListAdapter adapter;

    private String currentFilter = null; // null = 全部

    private final String[] filterValues = {null, Status.ACTIVE, Status.DONE, Status.ABANDONED};
    private final int[] filterLabels = {
            R.string.status_all, R.string.status_active,
            R.string.status_done, R.string.status_abandoned
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new Repository(this);
        filterContainer = findViewById(R.id.filterContainer);
        recycler = findViewById(R.id.recyclerLists);
        emptyView = findViewById(R.id.emptyView);

        adapter = new ListAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        buildFilterChips();
        findViewById(R.id.fabNewList).setOnClickListener(v -> showNewListDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLists();
    }

    private void buildFilterChips() {
        filterContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < filterValues.length; i++) {
            TextView chip = (TextView) inflater.inflate(
                    R.layout.item_filter_chip, filterContainer, false);
            chip.setText(filterLabels[i]);
            final String value = filterValues[i];
            chip.setOnClickListener(v -> {
                currentFilter = value;
                updateChipSelection();
                loadLists();
            });
            chip.setTag(value == null ? "ALL" : value);
            filterContainer.addView(chip);
        }
        updateChipSelection();
    }

    private void updateChipSelection() {
        String selected = currentFilter == null ? "ALL" : currentFilter;
        for (int i = 0; i < filterContainer.getChildCount(); i++) {
            TextView chip = (TextView) filterContainer.getChildAt(i);
            boolean on = selected.equals(chip.getTag());
            chip.setBackgroundResource(on
                    ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            chip.setTextColor(getResources().getColor(on
                    ? R.color.on_primary_container : R.color.text_secondary, getTheme()));
        }
    }

    private void loadLists() {
        AppExecutors.disk(() -> {
            List<ShopList> data = repo.getLists(currentFilter);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                adapter.submit(data);
                emptyView.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
                recycler.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void showNewListDialog() {
        Dialogs.editList(this, null, (title, note) -> {
            AppExecutors.disk(() -> {
                ShopList list = repo.insertList(title, note);
                AppExecutors.main(() -> openDetail(list.id));
            });
        });
    }

    private void openDetail(long listId) {
        Intent i = new Intent(this, ListDetailActivity.class);
        i.putExtra(EXTRA_LIST_ID, listId);
        startActivity(i);
    }

    private void showListActions(ShopList list) {
        String[] labels = {
                getString(R.string.menu_edit_list),
                getString(R.string.menu_mark_done),
                getString(R.string.menu_mark_abandoned),
                getString(R.string.menu_delete_list)
        };
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(list.title)
                .setItems(labels, (d, which) -> {
                    switch (which) {
                        case 0:
                            Dialogs.editList(this, list, (title, note) ->
                                    AppExecutors.disk(() -> {
                                        repo.updateList(list.id, title, note);
                                        AppExecutors.main(this::loadLists);
                                    }));
                            break;
                        case 1:
                            askStatus(list, Status.DONE);
                            break;
                        case 2:
                            askStatus(list, Status.ABANDONED);
                            break;
                        case 3:
                            deleteList(list);
                            break;
                    }
                })
                .show();
    }

    private void askStatus(ShopList list, String target) {
        Dialogs.status(this, true, target, list.statusReason, reason ->
                AppExecutors.disk(() -> {
                    repo.updateListStatus(list.id, target, reason);
                    AppExecutors.main(this::loadLists);
                }));
    }

    private void deleteList(ShopList list) {
        Dialogs.confirm(this, R.string.dialog_delete_list, R.string.delete_list_msg, true, () ->
                AppExecutors.disk(() -> {
                    List<String> files = repo.deleteList(list.id);
                    for (String f : files) {
                        ReceiptStorage.delete(getApplicationContext(), f);
                    }
                    AppExecutors.main(this::loadLists);
                }));
    }

    // ------------------------------------------------------------------
    // 列表 Adapter
    // ------------------------------------------------------------------

    private class ListAdapter extends RecyclerView.Adapter<ListAdapter.VH> {

        private final List<ShopList> data = new ArrayList<>();

        void submit(List<ShopList> next) {
            data.clear();
            data.addAll(next);
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_list, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            ShopList list = data.get(position);
            h.tvTitle.setText(list.title);
            h.tvTitle.setAlpha(StatusUi.nameAlpha(list.status));
            StatusUi.apply(MainActivity.this, h.tvBadge, list.status, true);

            if (list.note == null || list.note.isEmpty()) {
                h.tvNote.setVisibility(View.GONE);
            } else {
                h.tvNote.setVisibility(View.VISIBLE);
                h.tvNote.setText(list.note);
            }

            if (list.statusReason == null || list.statusReason.isEmpty()) {
                h.tvReason.setVisibility(View.GONE);
            } else {
                h.tvReason.setVisibility(View.VISIBLE);
                h.tvReason.setText(getString(R.string.reason_display, list.statusReason));
            }

            h.tvProgress.setText(getString(R.string.list_progress, list.doneCount, list.itemCount));
            h.tvReceiptCount.setText(getString(R.string.list_receipt_count, list.receiptCount));
            h.tvReceiptCount.setVisibility(list.receiptCount > 0 ? View.VISIBLE : View.GONE);
            h.tvUpdated.setText(getString(R.string.list_updated, DateUtils.format(list.updatedAt)));

            h.itemView.setOnClickListener(v -> openDetail(list.id));
            h.itemView.setOnLongClickListener(v -> {
                showListActions(list);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvTitle;
            final TextView tvBadge;
            final TextView tvNote;
            final TextView tvReason;
            final TextView tvProgress;
            final TextView tvReceiptCount;
            final TextView tvUpdated;

            VH(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tvTitle);
                tvBadge = v.findViewById(R.id.tvStatusBadge);
                tvNote = v.findViewById(R.id.tvNote);
                tvReason = v.findViewById(R.id.tvReason);
                tvProgress = v.findViewById(R.id.tvProgress);
                tvReceiptCount = v.findViewById(R.id.tvReceiptCount);
                tvUpdated = v.findViewById(R.id.tvUpdated);
            }
        }
    }
}
