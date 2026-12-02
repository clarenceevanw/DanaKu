package com.danaku

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.danaku.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var storage: FinanceStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        storage = FinanceStorage(this)

        setupNavigation()

        if (savedInstanceState == null) {
            selectTab(R.id.nav_home)
        }
    }

    fun selectTab(itemId: Int) {
        binding.bottomNav.selectedItemId = itemId
    }

    private fun setupNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    binding.tvToolbarTitle.setText(R.string.app_name)
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_transactions -> {
                    binding.tvToolbarTitle.setText(R.string.title_transactions)
                    loadFragment(AllTransactionsFragment())
                    true
                }
                R.id.nav_report -> {
                    binding.tvToolbarTitle.setText(R.string.title_report)
                    loadFragment(ReportFragment())
                    true
                }
                R.id.nav_category -> {
                    binding.tvToolbarTitle.setText(R.string.title_category)
                    loadFragment(CategoryFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
