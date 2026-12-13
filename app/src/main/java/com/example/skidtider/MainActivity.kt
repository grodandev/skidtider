package com.example.skidtider

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider

class MainActivity : ComponentActivity() {
    private lateinit var vm: ScheduleViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm = ViewModelProvider(this)[ScheduleViewModel::class.java]
        setContent { SkidtiderTheme { SkidtiderApp(vm) } }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshIfStale()
    }
}
