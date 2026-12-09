package com.example.staysync.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.staysync.R;
import com.example.staysync.utils.DateUtil;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.slider.RangeSlider;

import java.util.ArrayList;
import java.util.List;

public class FilterBottomSheet extends BottomSheetDialogFragment {

    public interface FilterListener {
        void onFilterApplied(
                float minPrice,
                float maxPrice,
                ArrayList<String> types,
                int capacity,
                String sort
        );
    }

    private FilterListener listener;

    private float minPrice;
    private float maxPrice;
    private float selectedMin;
    private float selectedMax;

    private int capacity = 1;
    private String sort = "";

    private ArrayList<String> selectedTypes = new ArrayList<>();
    private ArrayList<String> availableTypes = new ArrayList<>();

    public FilterBottomSheet(
            float minPrice,
            float maxPrice,
            ArrayList<String> selectedTypes,
            int capacity,
            String sort,
            ArrayList<String> availableTypes,
            FilterListener listener
    ) {
        this.minPrice = minPrice;
        this.maxPrice = Math.max(maxPrice, minPrice + 1);
        this.selectedMin = minPrice;
        this.selectedMax = maxPrice;
        this.selectedTypes = new ArrayList<>(selectedTypes);
        this.capacity = Math.max(1, capacity);
        this.sort = sort;
        this.availableTypes = availableTypes;
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.bottom_sheet_filter, container, false);

        RangeSlider slider = view.findViewById(R.id.sliderPrice);
        TextView tvPrice = view.findViewById(R.id.tvPriceRange);
        TextView tvCapacity = view.findViewById(R.id.tvCapacity);

        ChipGroup typeGroup = view.findViewById(R.id.chipGroupFilterType);
        ChipGroup sortGroup = view.findViewById(R.id.chipGroupSort);

        slider.setValueFrom(minPrice);
        slider.setValueTo(maxPrice);
        slider.setValues(selectedMin, selectedMax);

        updatePriceText(tvPrice, selectedMin, selectedMax);

        slider.addOnChangeListener((s, value, fromUser) -> {
            List<Float> values = s.getValues();
            selectedMin = values.get(0);
            selectedMax = values.get(1);
            updatePriceText(tvPrice, selectedMin, selectedMax);
        });

        for (String type : availableTypes) {
            Chip chip = createChip(type, false);
            chip.setChecked(selectedTypes.contains(type));
            typeGroup.addView(chip);
        }

        String[] sorts = {
                "Terdekat",
                "Termurah",
                "Termahal",
                "Rating tertinggi"
        };

        String[] sortValues = {
                "nearby",
                "cheapest",
                "expensive",
                "rating"
        };

        for (int i = 0; i < sorts.length; i++) {
            Chip chip = createChip(sorts[i], true);
            chip.setTag(sortValues[i]);
            chip.setChecked(sort.equals(sortValues[i]));

            sortGroup.addView(chip);
        }

        tvCapacity.setText(String.valueOf(capacity));

        view.findViewById(R.id.btnCapacityMinus).setOnClickListener(v -> {
            if (capacity > 1) {
                capacity--;
                tvCapacity.setText(String.valueOf(capacity));
            }
        });

        view.findViewById(R.id.btnCapacityPlus).setOnClickListener(v -> {
            capacity++;
            tvCapacity.setText(String.valueOf(capacity));
        });

        view.findViewById(R.id.btnResetFilter).setOnClickListener(v -> {
            selectedMin = minPrice;
            selectedMax = maxPrice;
            selectedTypes.clear();
            capacity = 1;
            sort = "";

            slider.setValues(selectedMin, selectedMax);
            tvCapacity.setText("1");
            typeGroup.clearCheck();
            sortGroup.clearCheck();

            updatePriceText(tvPrice, selectedMin, selectedMax);
        });

        view.findViewById(R.id.btnApplyFilter).setOnClickListener(v -> {
            selectedTypes.clear();

            for (int i = 0; i < typeGroup.getChildCount(); i++) {
                Chip chip = (Chip) typeGroup.getChildAt(i);

                if (chip.isChecked()) {
                    selectedTypes.add(chip.getText().toString());
                }
            }

            int checkedId = sortGroup.getCheckedChipId();

            if (checkedId != View.NO_ID) {
                Chip selectedChip = sortGroup.findViewById(checkedId);
                sort = String.valueOf(selectedChip.getTag());
            } else {
                sort = "";
            }

            if (listener != null) {
                listener.onFilterApplied(
                        selectedMin,
                        selectedMax,
                        selectedTypes,
                        capacity,
                        sort
                );
            }

            dismiss();
        });

        return view;
    }

    private Chip createChip(String text, boolean singleSelection) {
        Chip chip = new Chip(requireContext());
        chip.setText(text);
        chip.setCheckable(true);
        chip.setClickable(true);
        chip.setChipBackgroundColorResource(
                com.google.android.material.R.color.m3_chip_background_color
        );
        chip.setTextColor(
                getResources().getColorStateList(
                        R.color.filter_chip_text,
                        requireContext().getTheme()
                )
        );
        chip.setChipStrokeWidth(1f);
        chip.setChipStrokeColorResource(R.color.filter_chip_stroke);
        return chip;
    }

    private void updatePriceText(TextView textView, float min, float max) {
        textView.setText(
                DateUtil.rupiah(min) + " - " + DateUtil.rupiah(max)
        );
    }
}