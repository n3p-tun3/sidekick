package io.github.n3p_tun3.sidekick.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import io.github.n3p_tun3.sidekick.Apps;
import io.github.n3p_tun3.sidekick.Guard;
import io.github.n3p_tun3.sidekick.GuardState;
import io.github.n3p_tun3.sidekick.MainActivity;
import io.github.n3p_tun3.sidekick.R;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.Switch;

final class StatusCell extends FrameLayout {
    private static final int HEIGHT = 88;
    private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable mask;
    private final AnimatedTextView title;
    private final TextView sub;
    private final Switch toggle;
    private final Motion.Value tint = new Motion.Value(this, 350, 0);
    private boolean on;

    StatusCell(MainActivity act) {
        super(act);
        mask = act.getDrawable(R.drawable.ic_mask).mutate();
        setBackground(Theme.getSelectorDrawable(true));
        title = new AnimatedTextView(act, true, true, false);
        title.setAnimationProperties(.35f, 0, 350, CubicBezierInterpolator.EASE_OUT_QUINT);
        title.setTextSize(Ui.sp(18));
        title.setTextColor(Ui.text);
        title.setTypeface(Ui.BOLD);
        sub = Ui.label(act, "", 14, Ui.muted, null);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        toggle = new Switch(act);
        toggle.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
        title.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        sub.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        toggle.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(title, at(Ui.MATCH, 28, Gravity.TOP, 84, 18, 72));
        addView(sub, at(Ui.MATCH, Ui.WRAP, Gravity.TOP, 84, 46, 72));
        addView(toggle, at(37, 20, Gravity.END | Gravity.CENTER_VERTICAL, 0, 0, 22));
        setOnClickListener(v -> Guard.toggle(act));
    }

    private static LayoutParams at(int w, int h, int gravity, int left, int top, int right) {
        LayoutParams p = new LayoutParams(w > 0 ? Ui.dp(w) : w, h > 0 ? Ui.dp(h) : h, gravity);
        p.setMargins(Ui.dp(left), Ui.dp(top), Ui.dp(right), 0);
        return p;
    }

    void set(GuardState s, boolean animate) {
        on = s.devOn();
        title.setText(getContext().getString(on ? R.string.status_on : R.string.status_off), animate && Motion.rich());
        sub.setText(s.hiddenFor() != null ? getContext().getString(R.string.status_hidden_for, Apps.label(getContext(), s.hiddenFor()))
                : getContext().getString(debugging(s)));
        toggle.setChecked(on, animate);
        setContentDescription(title.getText() + ", " + sub.getText());
        invalidate();
    }

    private static int debugging(GuardState s) {
        if (s.adbOn()) return s.wifiAdbOn() ? R.string.status_usb_wifi_on : R.string.status_usb_on;
        return s.wifiAdbOn() ? R.string.status_wifi_on : R.string.status_usb_off;
    }

    @Override
    protected void onMeasure(int w, int h) {
        super.onMeasure(w, MeasureSpec.makeMeasureSpec(Math.max(Ui.dp(HEIGHT), Ui.dp(60) + sub.getLineHeight()), MeasureSpec.EXACTLY));
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        float t = tint.to(on ? 1 : 0);
        int cx = Ui.dp(44), cy = getHeight() / 2, half = Ui.dp(16);
        circle.setColor(ColorUtils.blendARGB(Ui.fill, Ui.accent, t));
        c.drawCircle(cx, cy, Ui.dp(25), circle);
        mask.setTint(ColorUtils.blendARGB(Ui.muted, Ui.onAccent, t));
        mask.setBounds(cx - half, cy - half, cx + half, cy + half);
        mask.draw(c);
        super.dispatchDraw(c);
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(on);
    }
}
