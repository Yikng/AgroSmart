package com.example.agrosmartapp;

import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

public class GuidesFragment extends Fragment {

    ImageView DiseaseAdvisory, PestManagement, CropCultivation, FarmManagement;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle("Tutorials and Guides");

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).updateNavigationDrawerSelection(R.id.nav_guides);
        }

        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_guides, container, false);

        // 获取控件
        DiseaseAdvisory = view.findViewById(R.id.Disease_background);
        PestManagement = view.findViewById(R.id.pest_background);
        CropCultivation = view.findViewById(R.id.crop_background);
        FarmManagement = view.findViewById(R.id.farm_background);

        // Set onClickListener for DiseaseAdvisoryPage
        DiseaseAdvisory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create the new fragment instance
                Fragment disease_AdvisoryFragment = new DiseaseAdvisoryFragment();

                // Begin the fragment transaction
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();

                // Replace the current fragment with the new one
                transaction.replace(R.id.fragment_container, disease_AdvisoryFragment);

                // Add the transaction to the back stack so the user can navigate back
                transaction.addToBackStack(null);

                // Commit the transaction
                transaction.commit();
            }
        });

        // Set onClickListener for PestManagementPage
        PestManagement.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create the new fragment instance
                Fragment pest_ManagementFragment = new PestManagementFragment();

                // Begin the fragment transaction
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();

                // Replace the current fragment with the new one
                transaction.replace(R.id.fragment_container, pest_ManagementFragment);

                // Add the transaction to the back stack so the user can navigate back
                transaction.addToBackStack(null);

                // Commit the transaction
                transaction.commit();
            }
        });

        // Set onClickListener for CropCultivationPage
        CropCultivation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create the new fragment instance
                Fragment crop_CultivationFragment = new CropCultivationFragment();

                // Begin the fragment transaction
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();

                // Replace the current fragment with the new one
                transaction.replace(R.id.fragment_container, crop_CultivationFragment);

                // Add the transaction to the back stack so the user can navigate back
                transaction.addToBackStack(null);

                // Commit the transaction
                transaction.commit();
            }
        });

        // Set onClickListener for FarmManagementPage
        FarmManagement.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create the new fragment instance
                Fragment farm_ManagementFragment = new FarmManagementFragment();

                // Begin the fragment transaction
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();

                // Replace the current fragment with the new one
                transaction.replace(R.id.fragment_container, farm_ManagementFragment);

                // Add the transaction to the back stack so the user can navigate back
                transaction.addToBackStack(null);

                // Commit the transaction
                transaction.commit();
            }
        });

        return view;
    }
}