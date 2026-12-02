package com.qitry.buylist.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.qitry.buylist.R;
import com.qitry.buylist.data.ShopItem;
import com.qitry.buylist.data.ShopList;
import com.qitry.buylist.data.Status;
import com.qitry.buylist.util.DateUtils;

/** 所有编辑 / 状态 / 确认对话框的统一入口，避免 Activity 里堆重复代码 */
public final class Dialogs {

    public interface TextCallback {
        void onText(String a, String b);
    }

    public interface ItemCallback {
        void onItem(String name, String quantity, String note);
    }

    public interface ReasonCallback {
        void onReason(String reason);
    }

    public interface Action {
        void run();
    }

    private Dialogs() {
    }

    private static void showKeyboard(EditText et) {
        et.post(() -> {
            et.requestFocus();
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) et.getContext()
                            .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(et, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    /** 新建 / 编辑清单 */
    public static void editList(Context context, ShopList existing, TextCallback cb) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_edit_list, null);
        EditText etTitle = view.findViewById(R.id.etTitle);
        EditText etNote = view.findViewById(R.id.etNote);
        if (existing != null) {
            etTitle.setText(existing.title);
            etTitle.setSelection(etTitle.length());
            etNote.setText(existing.note);
        } else {
            String defaultTitle = DateUtils.defaultListTitle(context);
            etTitle.setText(defaultTitle);
            etTitle.setSelection(defaultTitle.length());
        }
        int titleRes = existing == null ? R.string.dialog_new_list : R.string.dialog_edit_list;
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(titleRes)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(context, R.string.toast_title_required, Toast.LENGTH_SHORT).show();
                return;
            }
            cb.onText(title, etNote.getText().toString().trim());
            dialog.dismiss();
        }));
        dialog.show();
        showKeyboard(etTitle);
    }

    /** 新建 / 编辑物品 */
    public static void editItem(Context context, ShopItem existing, ItemCallback cb) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_edit_item, null);
        EditText etName = view.findViewById(R.id.etName);
        EditText etQuantity = view.findViewById(R.id.etQuantity);
        EditText etNote = view.findViewById(R.id.etNote);
        if (existing != null) {
            etName.setText(existing.name);
            etName.setSelection(etName.length());
            etQuantity.setText(existing.quantity);
            etNote.setText(existing.note);
        }
        int titleRes = existing == null ? R.string.dialog_new_item : R.string.dialog_edit_item;
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(titleRes)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(context, R.string.toast_item_name_required, Toast.LENGTH_SHORT).show();
                return;
            }
            cb.onItem(name,
                    etQuantity.getText().toString().trim(),
                    etNote.getText().toString().trim());
            dialog.dismiss();
        }));
        dialog.show();
        showKeyboard(etName);
    }

    /** 标记完成 / 放弃，原因可选填写 */
    public static void status(Context context, boolean isList, String targetStatus,
                              String currentReason, ReasonCallback cb) {
        boolean done = Status.isDone(targetStatus);
        int titleRes;
        if (isList) {
            titleRes = done ? R.string.mark_list_done : R.string.mark_list_abandoned;
        } else {
            titleRes = done ? R.string.mark_item_done : R.string.mark_item_abandoned;
        }
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_status, null);
        TextView tvLabel = view.findViewById(R.id.tvReasonLabel);
        EditText etReason = view.findViewById(R.id.etReason);
        tvLabel.setText(context.getString(R.string.reason_label,
                context.getString(R.string.optional)));
        etReason.setHint(done ? R.string.reason_done_hint : R.string.reason_abandoned_hint);
        if (currentReason != null && !currentReason.isEmpty()) {
            etReason.setText(currentReason);
            etReason.setSelection(etReason.length());
        }
        new AlertDialog.Builder(context)
                .setTitle(titleRes)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (d, w) ->
                        cb.onReason(etReason.getText().toString().trim()))
                .show();
    }

    /** 通用确认框，destructive 为 true 时确认按钮使用危险色 */
    public static void confirm(Context context, int titleRes, int msgRes, Action action) {
        confirm(context, titleRes, msgRes, false, action);
    }

    public static void confirm(Context context, int titleRes, int msgRes,
                               boolean destructive, Action action) {
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(titleRes)
                .setMessage(msgRes)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (d, w) -> action.run())
                .create();
        dialog.setOnShowListener(d -> {
            if (destructive) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setTextColor(context.getColor(R.color.danger));
            }
        });
        dialog.show();
    }
}
