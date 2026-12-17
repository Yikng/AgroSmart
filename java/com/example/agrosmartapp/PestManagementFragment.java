package com.example.agrosmartapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class PestManagementFragment extends Fragment {

    private ImageView previousButton, ratsAndMiceImage;
    private RecyclerView pestRecyclerView;
    private PestAdapter pestAdapter;
    private List<Pest> pestList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_pest_management, container, false);
        previousButton = view.findViewById(R.id.P_menu_icon);
        ratsAndMiceImage = view.findViewById(R.id.todays_pest_image);

        // 初始化 RecyclerView
        pestRecyclerView = view.findViewById(R.id.otherPestRecyclerView);
        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(), 2);
        pestRecyclerView.setLayoutManager(gridLayoutManager);

        pestList = new ArrayList<>();
        pestList.add(new Pest("Aphids", R.drawable.aphids));
        pestList.add(new Pest("Spider Mites", R.drawable.spider_mites));
        pestList.add(new Pest("Caterpillar", R.drawable.caterpillar));
        pestList.add(new Pest("Cucumber Beetles", R.drawable.cucumber_beetles));
        pestList.add(new Pest("Root-Knot\nNematodes", R.drawable.root_knot_nematodes));

        pestAdapter = new PestAdapter(pestList, this);
        pestRecyclerView.setAdapter(pestAdapter);

        // 返回按钮，替换为 GuidesFragment
        if (previousButton != null) {
            previousButton.setOnClickListener(v -> {
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new GuidesFragment());
                transaction.addToBackStack(null);
                transaction.commit();
            });
        }

        // 点击今日害虫图标，切换到 RatsAndMiceInfoFragment
        if (ratsAndMiceImage != null) {
            ratsAndMiceImage.setOnClickListener(v -> {
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, new rats_n_mice_info());
                transaction.addToBackStack(null);
                transaction.commit();
            });
        }

        return view;
    }

    public static class Pest {
        private final String name;
        private final int imageResId;
        public Pest(String name, int imageResId) {
            this.name = name;
            this.imageResId = imageResId;
        }
        public String getName() { return name; }
        public int getImageResId() { return imageResId; }
    }

    public static class PestAdapter extends RecyclerView.Adapter<PestAdapter.PestViewHolder> {
        private final List<Pest> pestList;
        private final Fragment parentFragment;

        public PestAdapter(List<Pest> pestList, Fragment parentFragment) {
            this.pestList = pestList;
            this.parentFragment = parentFragment;
        }
        @NonNull
        @Override
        public PestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.activity_pest_item, parent, false);
            return new PestViewHolder(view);
        }
        @Override
        public void onBindViewHolder(@NonNull PestViewHolder holder, int position) {
            Pest pest = pestList.get(position);
            holder.pestName.setText(pest.getName());
            holder.pestImage.setImageResource(pest.getImageResId());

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


            // 设置点击事件：根据位置替换为对应的 Pest 信息 Fragment / Other Pest Management Knowledge 点击事件 (Fragment)
            holder.itemView.setOnClickListener(v -> {
                Fragment targetFragment;
                switch (position) {
                    case 0:
                        targetFragment = new aphids_info();
                        break;
                    case 1:
                        targetFragment = new spider_mites_info();
                        break;
                    case 2:
                        targetFragment = new caterpillar_info();
                        break;
                    case 3:
                        targetFragment = new cucumber_beetles_info();
                        break;
                    case 4:
                        targetFragment = new root_knot_nematodes_info();
                        break;
                    default:
                        targetFragment = new PestManagementFragment();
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
            return pestList.size();
        }
        public static class PestViewHolder extends RecyclerView.ViewHolder {
            TextView pestName;
            ImageView pestImage;
            public PestViewHolder(@NonNull View itemView) {
                super(itemView);
                pestName = itemView.findViewById(R.id.pest_name);
                pestImage = itemView.findViewById(R.id.pest_image);
            }
        }
    }
}
