package com.example.projecttesting;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PhoneContactAdapter extends RecyclerView.Adapter<PhoneContactAdapter.ViewHolder> {

    public interface OnContactActionListener {
        void onContactAction(PhoneContact contact);
    }

    private List<PhoneContact> contactList;
    private boolean isTrustedList;
    private OnContactActionListener listener;
    private Set<String> trustedNumbers = new HashSet<>();

    public PhoneContactAdapter(List<PhoneContact> contactList, boolean isTrustedList,
                               OnContactActionListener listener) {
        this.contactList = contactList;
        this.isTrustedList = isTrustedList;
        this.listener = listener;
    }

    public void setTrustedNumbers(Set<String> trustedNumbers) {
        this.trustedNumbers = trustedNumbers;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, number;
        Button action;

        public ViewHolder(View view) {
            super(view);
            name = view.findViewById(R.id.tvName);
            number = view.findViewById(R.id.tvNumber);
            action = view.findViewById(R.id.btnAction);
        }
    }

    @Override
    public PhoneContactAdapter.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(PhoneContactAdapter.ViewHolder holder, int position) {
        PhoneContact contact = contactList.get(position);

        holder.name.setText(contact.getName());
        holder.number.setText(contact.getNumber());

        if (isTrustedList) {
            holder.action.setText("Remove");
            holder.action.setEnabled(true);
            holder.action.setAlpha(1f);
        } else {
            if (trustedNumbers.contains(contact.getNumber())) {
                holder.action.setText("Added");
                holder.action.setEnabled(false);
                holder.action.setAlpha(0.5f);
            } else {
                holder.action.setText("Add");
                holder.action.setEnabled(true);
                holder.action.setAlpha(1f);
            }
        }

        holder.action.setOnClickListener(v -> {
            if (listener != null) {
                listener.onContactAction(contact);
            }

            Toast.makeText(
                    v.getContext(),
                    isTrustedList ? "Contact removed" : "Contact added",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }

    @Override
    public int getItemCount() {
        return contactList.size();
    }
}