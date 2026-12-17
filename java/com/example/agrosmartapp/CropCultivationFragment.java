package com.example.agrosmartapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class CropCultivationFragment extends Fragment {

    private ImageView previousButton, organicFarmingImage; // VerticalFarmingImage 可根据需要添加
    private RecyclerView cropRecyclerView;
    private CropAdapter cropAdapter;
    private List<Crop> cropList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_crop_cultivation, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        previousButton = view.findViewById(R.id.C_menu_icon);
        organicFarmingImage = view.findViewById(R.id.todays_crop_image);
        cropRecyclerView = view.findViewById(R.id.otherCropRecyclerView);

        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), 2);
        cropRecyclerView.setLayoutManager(gridLayoutManager);

        cropList = new ArrayList<>();
        cropList.add(new Crop("Hydroponics", R.drawable.hydroponics));
        cropList.add(new Crop("Crop Rotation", R.drawable.crop_rotations));
        cropList.add(new Crop("Intercropping", R.drawable.intercropping));
        cropList.add(new Crop("Vertical\nFarming", R.drawable.vertical_farming));
        cropList.add(new Crop("Precision\nAgriculture", R.drawable.precision_agriculture));

        cropAdapter = new CropAdapter(cropList, this);
        cropRecyclerView.setAdapter(cropAdapter);

        if (previousButton != null) {
            previousButton.setOnClickListener(v -> {
                // back to GuidesFragment
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new GuidesFragment());
                transaction.addToBackStack(null);
                transaction.commit();
            });
        }

        if (organicFarmingImage != null) {
            organicFarmingImage.setOnClickListener(v -> {
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new organic_farming_info());
                transaction.addToBackStack(null);
                transaction.commit();
            });
        }
    }

    // Crop 数据模型及适配器
    public static class Crop {
        private final String name;
        private final int imageResId;
        public Crop(String name, int imageResId) {
            this.name = name;
            this.imageResId = imageResId;
        }
        public String getName() {
            return name;
        }
        public int getImageResId() {
            return imageResId;
        }
    }

    public static class CropAdapter extends RecyclerView.Adapter<CropAdapter.CropViewHolder> {
        private final List<Crop> cropList;
        private final Fragment parentFragment;

        public CropAdapter(List<Crop> cropList, Fragment parentFragment) {
            this.cropList = cropList;
            this.parentFragment = parentFragment;
        }
        @NonNull
        @Override
        public CropViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.activity_crop_item, parent, false);
            return new CropViewHolder(view);
        }
        @Override
        public void onBindViewHolder(@NonNull CropViewHolder holder, int position) {
            Crop crop = cropList.get(position);
            holder.cropName.setText(crop.getName());
            holder.cropImage.setImageResource(crop.getImageResId());

            // 根据位置设置顶部间距
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();
            if (position == 1) {
                params.topMargin = 290;
            } else if (position == 0) {
                params.topMargin = 0;
            } else if (position % 2 == 0) {
                params.topMargin = -290;
            }
            holder.itemView.setLayoutParams(params);

            // 点击事件：根据 position 替换为相应的详情 Fragment
            holder.itemView.setOnClickListener(v -> {
                Fragment targetFragment;
                switch (position) {
                    case 0: // "Hydroponics"
                        targetFragment = new hydroponics_info();
                        break;
                    case 1: // "Crop Rotation"
                        targetFragment = new crop_rotations_info();
                        break;
                    case 2: // "Intercropping"
                        targetFragment = new intercropping_info();
                        break;
                    case 3: // "Vertical Farming"
                        targetFragment = new vertical_farming_info();
                        break;
                    case 4: // "Precision Agriculture"
                        targetFragment = new precision_agriculture_info();
                        break;
                    default:
                        targetFragment = new CropCultivationFragment();
                        break;
                }
                // 替换当前容器内的 Fragment
                parentFragment.getParentFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, targetFragment)
                        .addToBackStack(null)
                        .commit();
            });
        }
        @Override
        public int getItemCount() {
            return cropList.size();
        }
        public static class CropViewHolder extends RecyclerView.ViewHolder {
            TextView cropName;
            ImageView cropImage;
            public CropViewHolder(@NonNull View itemView) {
                super(itemView);
                cropName = itemView.findViewById(R.id.crop_name);
                cropImage = itemView.findViewById(R.id.crop_image);
            }
        }
    }
}
