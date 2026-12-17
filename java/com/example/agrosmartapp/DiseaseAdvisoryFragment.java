package com.example.agrosmartapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class DiseaseAdvisoryFragment extends Fragment {

    private ImageView previousButton, powderyMildewImage;
    // RecyclerView 用于显示疾病列表
    private RecyclerView diseaseRecyclerView;
    private DiseaseAdapter diseaseAdapter;
    private List<Disease> diseaseList;


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_disease_advisory, container, false);

        previousButton = view.findViewById(R.id.D_menu_icon);
        powderyMildewImage = view.findViewById(R.id.todays_disease_image);

        // 初始化疾病列表
        diseaseRecyclerView = view.findViewById(R.id.otherDiseasesRecyclerView);
        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), 2);
        diseaseRecyclerView.setLayoutManager(gridLayoutManager);

        diseaseList = new ArrayList<>();
        diseaseList.add(new Disease("Tomato Yellow\nLeaf Curl Virus", R.drawable.tomato_yellow_leaf_curl_virus));
        diseaseList.add(new Disease("Bean Golden\nMosaic Virus", R.drawable.bean_golden_mosaic_virus));
        diseaseList.add(new Disease("Apple Mosaic Virus", R.drawable.apple_mosaic_virus));
        diseaseList.add(new Disease("Rusts", R.drawable.rusts));
        diseaseList.add(new Disease("Tobacco Mosaic Virus", R.drawable.tobacco_mosaic_virus));

        diseaseAdapter = new DiseaseAdapter(diseaseList, this);
        diseaseRecyclerView.setAdapter(diseaseAdapter);


        if (previousButton != null) {
            previousButton.setOnClickListener(v -> {
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new GuidesFragment());
                transaction.addToBackStack(null);
                transaction.commit();
            });
        }

        if (powderyMildewImage != null) {
            powderyMildewImage.setOnClickListener(v -> {
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new powdery_mildew_info());
                transaction.addToBackStack(null);
                transaction.commit();
            });
        }

        return view;
    }

    // Disease 数据模型及适配器（疾病列表）
    public static class Disease {
        private final String name;
        private final int imageResId;

        public Disease(String name, int imageResId) {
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

    public static class DiseaseAdapter extends RecyclerView.Adapter<DiseaseAdapter.DiseaseViewHolder> {
        private final List<Disease> diseaseList;
        private final Fragment parentFragment;

        public DiseaseAdapter(List<Disease> diseaseList, Fragment parentFragment) {
            this.diseaseList = diseaseList;
            this.parentFragment = parentFragment;
        }

        @NonNull
        @Override
        public DiseaseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.activity_disease_item, parent, false);
            return new DiseaseViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull DiseaseViewHolder holder, int position) {
            Disease disease = diseaseList.get(position);
            holder.diseaseName.setText(disease.getName());
            holder.diseaseImage.setImageResource(disease.getImageResId());

            // 设置特定位置的顶部间距
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();

            if (position == 1) {
                params.topMargin = 290;
            } else if (position == 0){
                params.topMargin = 0;
            }else if (position % 2 == 0) {
                params.topMargin = -290;
            }

            holder.itemView.setLayoutParams(params);

            // Other Disease Advisory Knowledge 点击事件
            holder.itemView.setOnClickListener(v -> {
                Fragment targetFragment;
                switch (position) {
                    case 0: // "Tomato Yellow Leaf Curl Virus"
                        targetFragment = new tomato_yellow_leaf_curl_virus_info();
                        break;
                    case 1: // "Bean Golden Mosaic Virus"
                        targetFragment = new bean_golden_mosaic_virus_info();
                        break;
                    case 2: // "Apple Mosaic Virus"
                        targetFragment = new apple_mosaic_virus_info();
                        break;
                    case 3: // "Rusts"
                        targetFragment = new rusts_info();
                        break;
                    case 4: // "Tobacco Mosaic Virus"
                        targetFragment = new tobacco_mosaic_virus_info();
                        break;
                    default:
                        targetFragment = new DiseaseAdvisoryFragment();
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
            return diseaseList.size();
        }

        public static class DiseaseViewHolder extends RecyclerView.ViewHolder {
            TextView diseaseName;
            ImageView diseaseImage;

            public DiseaseViewHolder(@NonNull View itemView) {
                super(itemView);
                diseaseName = itemView.findViewById(R.id.disease_name);
                diseaseImage = itemView.findViewById(R.id.disease_image);
            }
        }
    }
}