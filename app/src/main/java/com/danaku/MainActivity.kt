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
    }

    private fun setupNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    binding.toolbar.setTitle(R.string.app_name)
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_category -> {
                    binding.toolbar.setTitle(R.string.title_category)
                    loadFragment(CategoryFragment())
                    true
                }
                R.id.nav_income -> {
                    binding.toolbar.setTitle(R.string.title_income)
                    loadFragment(TransactionFragment.newInstance(TransactionType.INCOME))
                    true
                }
                R.id.nav_expense -> {
                    binding.toolbar.setTitle(R.string.title_expense)
                    loadFragment(TransactionFragment.newInstance(TransactionType.EXPENSE))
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
