package com.nightcodelabs.devicewatch.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.nightcodelabs.devicewatch.R;
import com.nightcodelabs.devicewatch.model.DeviceInfo;

import java.util.ArrayList;
import java.util.List;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.ViewHolder> {

    public interface OnDeviceClickListener {
        void onDeviceClick(DeviceInfo device);
        void onDeviceLongClick(DeviceInfo device);
    }

    private List<DeviceInfo> devices = new ArrayList<>();
    private final Context context;
    private OnDeviceClickListener listener;

    public DeviceAdapter(Context context) {
        this.context = context;
    }

    public void setOnDeviceClickListener(OnDeviceClickListener listener) {
        this.listener = listener;
    }

    public void updateDevices(List<DeviceInfo> newDevices) {
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return devices.size(); }
            @Override public int getNewListSize() { return newDevices.size(); }
            @Override public boolean areItemsTheSame(int o, int n) {
                return devices.get(o).getDeviceId().equals(newDevices.get(n).getDeviceId());
            }
            @Override public boolean areContentsTheSame(int o, int n) {
                DeviceInfo a = devices.get(o), b = newDevices.get(n);
                return a.getBatteryLevel() == b.getBatteryLevel()
                        && a.isCharging() == b.isCharging()
                        && a.isOnline() == b.isOnline()
                        && a.getTemperature() == b.getTemperature();
            }
        });
        devices = new ArrayList<>(newDevices);
        diff.dispatchUpdatesTo(this);
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_device, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        DeviceInfo device = devices.get(position);
        h.bind(device);
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onDeviceClick(device);
        });
        h.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onDeviceLongClick(device);
            return true;
        });
    }

    @Override public int getItemCount() { return devices.size(); }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvModel, tvIp, tvBattery, tvTemp, tvStatus, tvAccessories;
        ProgressBar batteryProgress;
        ImageView ivOnline, ivMain, ivCharging;
        View cardRoot;

        ViewHolder(View itemView) {
            super(itemView);
            tvName        = itemView.findViewById(R.id.tvDeviceName);
            tvModel       = itemView.findViewById(R.id.tvDeviceModel);
            tvIp          = itemView.findViewById(R.id.tvIpAddress);
            tvBattery     = itemView.findViewById(R.id.tvBatteryLevel);
            tvTemp        = itemView.findViewById(R.id.tvTemperature);
            tvStatus      = itemView.findViewById(R.id.tvStatus);
            tvAccessories = itemView.findViewById(R.id.tvAccessories);
            batteryProgress = itemView.findViewById(R.id.batteryProgress);
            ivOnline      = itemView.findViewById(R.id.ivOnlineIndicator);
            ivMain        = itemView.findViewById(R.id.ivMainBadge);
            ivCharging    = itemView.findViewById(R.id.ivChargingIcon);
            cardRoot      = itemView.findViewById(R.id.cardRoot);
        }

        void bind(DeviceInfo d) {
            tvName.setText(d.getDeviceName());
            tvModel.setText(d.getDeviceModel() != null ? d.getDeviceModel() : "");
            tvIp.setText(d.getIpAddress());

            // Battery
            int bat = d.getBatteryLevel();
            tvBattery.setText(bat + "%");
            batteryProgress.setProgress(bat);

            int batteryColor = bat >= 50 ? R.color.battery_high
                    : bat >= 20 ? R.color.battery_medium : R.color.battery_low;
            batteryProgress.setProgressTintList(
                    ContextCompat.getColorStateList(context, batteryColor));
            tvBattery.setTextColor(ContextCompat.getColor(context, batteryColor));

            // Charging icon
            ivCharging.setVisibility(d.isCharging() ? View.VISIBLE : View.GONE);

            // Temperature
            float temp = d.getTemperature();
            tvTemp.setText(String.format("%.1f°C", temp));
            int tempColor = temp >= 42 ? R.color.temp_high
                    : temp >= 38 ? R.color.temp_medium : R.color.temp_normal;
            tvTemp.setTextColor(ContextCompat.getColor(context, tempColor));

            // Online status
            ivOnline.setColorFilter(ContextCompat.getColor(context,
                    d.isOnline() ? R.color.status_online : R.color.status_offline));
            tvStatus.setText(d.isOnline() ? "Online" : "Offline");
            tvStatus.setTextColor(ContextCompat.getColor(context,
                    d.isOnline() ? R.color.status_online : R.color.status_offline));

            // Main device badge
            ivMain.setVisibility(d.isMainDevice() ? View.VISIBLE : View.GONE);

            // Unregistered dim
            cardRoot.setAlpha(d.isRegistered() ? 1.0f : 0.5f);

            // Accessories summary
            if (d.getAccessories() != null && !d.getAccessories().isEmpty()) {
                long connected = d.getAccessories().stream()
                        .filter(a -> a.isConnected()).count();
                tvAccessories.setText(connected + " accessory connected");
                tvAccessories.setVisibility(View.VISIBLE);
            } else {
                tvAccessories.setVisibility(View.GONE);
            }
        }
    }
}
