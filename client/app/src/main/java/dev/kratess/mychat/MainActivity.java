package dev.kratess.mychat;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import androidx.navigation.ui.NavigationUI;

import dev.kratess.mychat.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupWithNavController(binding.navView, navController);

        binding.navView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            NavOptions navOptions = new NavOptions.Builder()
                    .setPopUpTo(navController.getGraph().getId(), false) // clears stack below destination
                    .build();

            if (id == R.id.navigation_profile) {
                navController.navigate(R.id.navigation_profile);
                return true;
            } else if (id == R.id.chats_graph) {
                navController.navigate(R.id.chats_graph, null, navOptions);
                return true;
            } else if (id == R.id.chat_graph) {
                navController.navigate(R.id.chat_graph);
                return true;
            }

            return false;
        });

        // Dont allow chat_graph
        /*BottomNavigationView navView = findViewById(R.id.nav_view);
        Menu menu = navView.getMenu();
        MenuItem item = menu.findItem(R.id.chat_graph);
        item.setEnabled(false);*/
    }

}