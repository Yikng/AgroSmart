package com.example.agrosmartapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class powdery_mildew_info extends Fragment {

    private ImageView previousButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        // 如果希望单独管理 Fragment 的 UI，建议创建 fragment_powdery_mildew_info.xml，
        // 这里暂时沿用原有的布局文件
        View view = inflater.inflate(R.layout.activity_powdery_mildew_info, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 获取控件时使用 view.findViewById()
        previousButton = view.findViewById(R.id.D_menu_icon);

        previousButton.setOnClickListener(v -> {
            // 根据你的需求，转换为 Fragment 的跳转方式
            // 例如，替换当前容器中的 Fragment 为 DiseaseAdvisoryFragment
            DiseaseAdvisoryFragment diseaseAdvisoryFragment = new DiseaseAdvisoryFragment();
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, diseaseAdvisoryFragment)
                    .addToBackStack(null)
                    .commit();
            // 如果你需要启动 Activity，也可以改为：
            // Intent intent = new Intent(getActivity(), DiseaseAdvisoryActivity.class);
            // startActivity(intent);
        });
    }
}
