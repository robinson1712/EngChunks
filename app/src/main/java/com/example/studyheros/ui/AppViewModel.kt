package com.example.studyheros.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.UserRepository
import com.example.studyheros.domain.Account

/**
 * Dữ liệu cho khung điều hướng ([AppRoot]): tài khoản và quyền admin. Sống cùng Activity nên dùng chung cho mọi màn.
 */
// PHỤC VỤ MÀN: AppRoot (khung điều hướng)
// GỌI: AuthRepository để lấy tài khoản; UserRepository để biết có phải admin; không ghi gì
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val account: Account get() = AuthRepository.account

    val isAdmin: Boolean get() = UserRepository.isAdmin
}
