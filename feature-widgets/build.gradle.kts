// Balloon outside its own screens: home screen widgets, the quick settings tile and notifications.
plugins { id("balloon.feature") }

dependencies { implementation(libs.androidx.glance.appwidget) }
