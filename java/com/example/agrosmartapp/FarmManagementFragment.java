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

public class FarmManagementFragment extends Fragment {

    private ImageView previousButton, irrigationManagementImage;
    private RecyclerView farmRecyclerView;
    private FarmAdapter farmAdapter;
    private List<Farm> farmList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_farm_management, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        previousButton = view.findViewById(R.id.F_menu_icon);
        irrigationManagementImage = view.findViewById(R.id.todays_farm_image);
        farmRecyclerView = view.findViewById(R.id.otherFarmRecyclerView);

        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), 2);
        farmRecyclerView.setLayoutManager(gridLayoutManager);

        farmList = new ArrayList<>();
        farmList.add(new Farm("Soil Fertility\nManagement", R.drawable.soil_fertility_management));
        farmList.add(new Farm("Harvest and\nPost-Harvest\nManagement", R.drawable.harvest_n_post_harvest_management));
        farmList.add(new Farm("Sustainable\nFarming Practices", R.drawable.sustainable_farming_practices));
        farmList.add(new Farm("Livestock\nIntegration", R.drawable.livestock_integration));
        farmList.add(new Farm("Farm Financial\nManagement", R.drawable.farm_financial_management));

        farmAdapter = new FarmAdapter(farmList, this);
        farmRecyclerView.setAdapter(farmAdapter);

        previousButton.setOnClickListener(v -> {
            // back to TutorialsGuidesFragment
            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, new GuidesFragment());
            transaction.addToBackStack(null);
            transaction.commit();
        });

        irrigationManagementImage.setOnClickListener(v -> {
            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, new irrigation_management_info());
            transaction.addToBackStack(null);
            transaction.commit();
        });
    }

    // Farm 数据模型
    public static class Farm {
        private final String name;
        private final int imageResId;

        public Farm(String name, int imageResId) {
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

    // FarmAdapter
    public static class FarmAdapter extends RecyclerView.Adapter<FarmAdapter.FarmViewHolder> {
        private final List<Farm> farmList;
        private final Fragment parentFragment;

        public FarmAdapter(List<Farm> farmList, Fragment parentFragment) {
            this.farmList = farmList;
            this.parentFragment = parentFragment;
        }

        @NonNull
        @Override
        public FarmViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.activity_farm_item, parent, false);
            return new FarmViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull FarmViewHolder holder, int position) {
            Farm farm = farmList.get(position);
            holder.farmName.setText(farm.getName());
            holder.farmImage.setImageResource(farm.getImageResId());

            // 设置顶部间距
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();

            if (position == 1) {
                params.topMargin = 290;
            } else if (position == 0){
                params.topMargin = 0;
            }else if (position % 2 == 0) {
                params.topMargin = -290;
            }

            holder.itemView.setLayoutParams(params);

            // 点击事件：根据位置替换为对应的详情 Fragment
            holder.itemView.setOnClickListener(v -> {
                Fragment targetFragment;
                switch (position) {
                    case 0: // Soil Fertility Management
                        targetFragment = new soil_fertility_management_info();
                        break;
                    case 1: // Harvest and Post-Harvest Management
                        targetFragment = new harvest_n_post_harvest_management_info();
                        break;
                    case 2: // Sustainable Farming Practices
                        targetFragment = new sustainable_farming_practices_info();
                        break;
                    case 3: // Livestock Integration
                        targetFragment = new livestock_integration_info();
                        break;
                    case 4: // Farm Financial Management
                        targetFragment = new farm_financial_management_info();
                        break;
                    default:
                        targetFragment = new FarmManagementFragment();
                        break;
                }
                parentFragment.getParentFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, targetFragment)
                        .addToBackStack(null)
                        .commit();
            });
        }

        @Override
        public int getItemCount() {
            return farmList.size();
        }

        public static class FarmViewHolder extends RecyclerView.ViewHolder {
            TextView farmName;
            ImageView farmImage;
            public FarmViewHolder(@NonNull View itemView) {
                super(itemView);
                farmName = itemView.findViewById(R.id.farm_name);
                farmImage = itemView.findViewById(R.id.farm_image);
            }
        }
    }
}
