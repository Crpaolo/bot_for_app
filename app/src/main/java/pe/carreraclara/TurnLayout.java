package pe.carreraclara;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Small native components shared by the three screens. */
final class TurnLayout {
  static final int PAPER = 0xfff5f7f3,
      WHITE = 0xffffffff,
      INK = 0xff152e28,
      MUTED = 0xff52655d,
      DARK = 0xff123d35,
      GREEN = 0xff00684d,
      MINT = 0xffa6f4ca,
      BORDER = 0xffdce5dd,
      SOFT = 0xffe5f2e9;
  final Context c;

  TurnLayout(Context c) {
    this.c = c;
  }

  int dp(int n) {
    return Math.round(c.getResources().getDisplayMetrics().density * n);
  }

  GradientDrawable shape(int color, int radius, int stroke) {
    GradientDrawable s = new GradientDrawable();
    s.setColor(color);
    s.setCornerRadius(dp(radius));
    if (stroke != 0) s.setStroke(dp(1), stroke);
    return s;
  }

  void pad(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  LinearLayout column() {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  LinearLayout row(LinearLayout parent) {
    LinearLayout l = new LinearLayout(c);
    l.setGravity(Gravity.CENTER_VERTICAL);
    parent.addView(l);
    return l;
  }

  void gap(LinearLayout parent, int n) {
    parent.addView(new Space(c), 1, dp(n));
  }

  void flex(LinearLayout parent, View child) {
    parent.addView(child, new LinearLayout.LayoutParams(0, -2, 1));
  }

  LinearLayout card(LinearLayout parent, int color) {
    LinearLayout box = column();
    box.setBackground(shape(color, 22, color == WHITE ? BORDER : 0));
    pad(box, 18, 17);
    parent.addView(box);
    return box;
  }

  TextView text(String value, int sp, int color, boolean bold) {
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setIncludeFontPadding(false);
    if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    return t;
  }

  TextView line(LinearLayout box, String value, int size, int color, boolean bold) {
    TextView t = text(value, size, color, bold);
    box.addView(t);
    return t;
  }

  Button button(String title, View.OnClickListener click) {
    Button b = new Button(c);
    b.setAllCaps(false);
    b.setText(title);
    b.setTextSize(15);
    b.setTypeface(Typeface.create("sans-serif-medium", 0));
    b.setStateListAnimator(null);
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setMinHeight(dp(48));
    pad(b, 9, 8);
    style(b, SOFT, GREEN, 14);
    b.setOnClickListener(click);
    return b;
  }

  void style(Button b, int color, int fg, int radius) {
    b.setTextColor(fg);
    b.setBackground(
        new RippleDrawable(ColorStateList.valueOf(0x263e8868), shape(color, radius, 0), null));
  }

  Button addButton(LinearLayout box, String title, View.OnClickListener click) {
    Button b = button(title, click);
    box.addView(b);
    return b;
  }

  EditText field(LinearLayout box, String title, String value, int id) {
    TextView caption = line(box, title, 14, MUTED, true);
    gap(box, 6);
    EditText e = new EditText(c);
    e.setSingleLine(true);
    e.setId(id);
    caption.setLabelFor(id);
    e.setText(value);
    e.setTextSize(17);
    e.setTextColor(INK);
    e.setMinHeight(dp(48));
    e.setHintTextColor(MUTED);
    e.setBackground(shape(PAPER, 12, BORDER));
    pad(e, 12, 9);
    box.addView(e);
    return e;
  }

  void icon(Button b, int res, int color) {
    Drawable d = c.getDrawable(res).mutate();
    d.setTint(color);
    d.setBounds(0, 0, dp(22), dp(22));
    b.setCompoundDrawables(null, d, null, null);
    b.setCompoundDrawablePadding(dp(3));
  }
}
