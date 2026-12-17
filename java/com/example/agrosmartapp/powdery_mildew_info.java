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
        
        View view = inflater.inflate(R.layout.activity_powdery_mildew_info, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        previousButton = view.findViewById(R.id.D_menu_icon);

        previousButton.setOnClickListener(v -> {
            
            DiseaseAdvisoryFragment diseaseAdvisoryFragment = new DiseaseAdvisoryFragment();
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, diseaseAdvisoryFragment)
                    .addToBackStack(null)
                    .commit();
            
        });
    }
}
