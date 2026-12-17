package com.example.agrosmartapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

public class tomato_yellow_leaf_curl_virus_info extends Fragment {

    private ImageView previousButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // 使用原有布局文件（建议创建专用 Fragment 布局文件）
        return inflater.inflate(R.layout.activity_tomato_yellow_leaf_curl_virus_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        previousButton = view.findViewById(R.id.D_menu_icon);

        previousButton.setOnClickListener(v -> {
            // 使用 FragmentTransaction 替换当前容器中的 Fragment
            FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, new DiseaseAdvisoryFragment());
            transaction.addToBackStack(null);
            transaction.commit();
        });
    }
}
