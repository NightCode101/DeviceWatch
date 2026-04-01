package com.nightcodelabs.devicewatch.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.nightcodelabs.devicewatch.R;
import com.nightcodelabs.devicewatch.model.AccessoryInfo;

import java.util.ArrayList;
import java.util.List;

public class AccessoryAdapter extends RecyclerView.Adapter<AccessoryAdapter.ViewHolder> {

    private List<AccessoryInfo> accessories = new ArrayList<>();
    private final Context context;

    public AccessoryAdapter(Context context) {
        this.context = context;
    }

    public void updateAccessories(List<AccessoryInfo> newList) {
        this.accessories = newList != null ? new ArrayList<>(newList) : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_accessory, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        AccessoryInfo acc = accessories.get(position);
        h.bind(acc);
    }

    @Override public int getItemCount() { return accessories.size(); }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvIcon, tvName, tvType, tvBattery, tvStatus;
        ProgressBar batteryProgress;

        ViewHolder(View itemView) {
            super(itemView);
            tvIcon        = itemView.findViewById(R.id.tvAccessoryIcon);
            tvName        = itemView.findViewById(R.id.tvAccessoryName);
            tvType        = itemView.findViewById(R.id.tvAccessoryType);
            tvBattery     = itemView.findViewById(R.id.tvAccessoryBattery);
            tvStatus      = itemView.findViewById(R.id.tvAccessoryStatus);
            batteryProgress = itemView.findViewById(R.id.accessoryBatteryProgress);
        }

        void bind(AccessoryInfo acc) {
            tvIcon.setText(acc.getTypeIcon());
            tvName.setText(acc.getName());
            tvType.setText(acc.getType() != null ? acc.getType() : "Device");

            // Connection status
            tvStatus.setText(acc.isConnected() ? "Connected" : "Disconnected");
            tvStatus.setTextColor(ContextCompat.getColor(context,
                    acc.isConnected() ? R.color.status_online : R.color.status_offline));

            // Battery
            if (acc.hasBattery()) {
                int bat = acc.getBatteryLevel();
                tvBattery.setText(bat + "%");
                batteryProgress.setProgress(bat);
                batteryProgress.setVisibility(View.VISIBLE);
                tvBattery.setVisibility(View.VISIBLE);

                int color = bat >= 50 ? R.color.battery_high
                        : bat >= 20 ? R.color.battery_medium : R.color.battery_low;
                batteryProgress.setProgressTintList(
                        ContextCompat.getColorStateList(context, color));
                tvBattery.setTextColor(ContextCompat.getColor(context, color));
            } else {
                tvBattery.setVisibility(View.GONE);
                batteryProgress.setVisibility(View.GONE);
            }
        }
    }
}
