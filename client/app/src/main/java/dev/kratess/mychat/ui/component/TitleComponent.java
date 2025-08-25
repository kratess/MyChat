package dev.kratess.mychat.ui.component;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import dev.kratess.mychat.R;

public class TitleComponent extends ConstraintLayout {

    private TextView textBack, textValue, textAction;

    public TitleComponent(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        inflate(context, R.layout.component_title, this);
        textBack = findViewById(R.id.title_back);
        textBack.setVisibility(View.GONE);
        textValue = findViewById(R.id.title_value);
        textAction = findViewById(R.id.title_action);
        textAction.setVisibility(View.GONE);
    }

    public TitleComponent showBack() {
        textBack.setVisibility(View.VISIBLE);
        return this;
    }

    public TitleComponent setTitle(String title) {
        textValue.setText(title);
        return this;
    }

    public TitleComponent setAction(String title) {
        textAction.setText(title);
        textAction.setVisibility(View.VISIBLE);
        return this;
    }

    public TitleComponent setBackClickListener(OnClickListener listener) {
        textBack.setOnClickListener(listener);
        return this;
    }

    public TitleComponent setActionClickListener(OnClickListener listener) {
        textAction.setOnClickListener(listener);
        return this;
    }
}