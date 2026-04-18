package com.campusbuzz.app.util;

import android.content.Context;
import com.campusbuzz.app.R;

public class CategoryColors {
    public static int forCategory(Context ctx, String category) {
        if (category == null) return ctx.getColor(R.color.cat_other);
        switch (category) {
            case "Tech":     return ctx.getColor(R.color.cat_tech);
            case "Music":    return ctx.getColor(R.color.cat_music);
            case "Sports":   return ctx.getColor(R.color.cat_sports);
            case "Art":      return ctx.getColor(R.color.cat_art);
            case "Food":     return ctx.getColor(R.color.cat_food);
            case "Academic": return ctx.getColor(R.color.cat_academic);
            case "Social":   return ctx.getColor(R.color.cat_social);
            default:         return ctx.getColor(R.color.cat_other);
        }
    }
}
