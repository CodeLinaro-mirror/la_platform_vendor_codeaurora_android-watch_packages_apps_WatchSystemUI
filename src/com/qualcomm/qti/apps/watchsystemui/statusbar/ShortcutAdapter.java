
/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.content.Context;
import android.view.KeyboardShortcutInfo;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import com.qualcomm.qti.apps.watchsystemui.R;

public class ShortcutAdapter extends RecyclerView.Adapter<ShortcutAdapter.ShortcutViewHolder> {
    private final Context context;
    private final List<KeyboardShortcutInfo> shortcuts;

    public ShortcutAdapter(Context context, List<KeyboardShortcutInfo> shortcuts) {
        this.context = context;
        this.shortcuts = shortcuts;
    }

    @NonNull
    @Override
    public ShortcutViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_shortcut, parent, false);
        return new ShortcutViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShortcutViewHolder holder, int position) {
        KeyboardShortcutInfo info = shortcuts.get(position);
        holder.label.setText(info.getLabel());

        if (info.getIcon() != null) {
            holder.icon.setImageIcon(info.getIcon());
            holder.icon.setVisibility(View.VISIBLE);
        } else {
            holder.icon.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return shortcuts.size();
    }

    public class ShortcutViewHolder extends RecyclerView.ViewHolder {
        public TextView label;
        public ImageView icon;

        public ShortcutViewHolder(@NonNull View itemView) {
            super(itemView);
            label = itemView.findViewById(R.id.shortcut_label);
            icon = itemView.findViewById(R.id.shortcut_icon);
        }
    }
}
