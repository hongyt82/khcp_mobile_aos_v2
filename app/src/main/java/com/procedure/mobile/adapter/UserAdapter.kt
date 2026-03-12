package com.procedure.mobile.adapter

import android.R
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.procedure.mobile.data.SocketUser

class UserAdapter(public var userList: List<SocketUser>) :
    RecyclerView.Adapter<UserAdapter.UserViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.simple_list_item_1, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        if (userList[position].TY.isNotBlank()) {
            holder.userName.text =
                "${userList[position].USER_NAME} (${userList[position].DEPT_NM}, ${userList[position].USER_ID} (${userList[position].TY}))"
        } else
            holder.userName.text =
                "${userList[position].USER_NAME} (${userList[position].DEPT_NM}, ${userList[position].USER_ID})"
    }

    override fun getItemCount(): Int {
        return userList.size
    }

    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var userName: TextView

        init {
            userName = itemView.findViewById(R.id.text1)
        }
    }
}
