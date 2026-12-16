package pl.warstwa.app.ui.orders;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.time.ZoneId;
import java.util.List;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.databinding.FragmentOrderDetailBinding;
import pl.warstwa.app.domain.Dates;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.OrderStatus;
import pl.warstwa.app.ui.common.BaseFragment;
import pl.warstwa.app.ui.common.Dialogs;
import pl.warstwa.app.ui.common.RefundDialog;
import static pl.warstwa.app.ui.common.Rows.row;
import static pl.warstwa.app.ui.common.Rows.text;

/** Szczegóły zamówienia: klient, pozycje, zwroty, historia zmian i przyciski kolejnych statusów. */
public final class OrderDetailFragment extends BaseFragment<FragmentOrderDetailBinding> {

    private static final String ARG_ORDER_ID = "orderId";

    private OrderDetailViewModel viewModel;

    public static OrderDetailFragment newInstance(long orderId) {
        Bundle arguments = new Bundle();
        arguments.putLong(ARG_ORDER_ID, orderId);
        OrderDetailFragment fragment = new OrderDetailFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    protected FragmentOrderDetailBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentOrderDetailBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(OrderDetailViewModel.class);
        viewModel.busy().observe(getViewLifecycleOwner(),
                busy -> binding().progress.setVisibility(busy ? View.VISIBLE : View.GONE));
        observeMessages(viewModel.messages());
        viewModel.order().observe(getViewLifecycleOwner(), this::show);
        viewModel.refunds().observe(getViewLifecycleOwner(), this::showRefunds);
        viewModel.load(requireArguments().getLong(ARG_ORDER_ID));
    }

    private void show(OrderDto order) {
        Context context = requireContext();
        OrderStatus status = order.orderStatus();
        FragmentOrderDetailBinding binding = binding();
        binding.textNumber.setText(order.number());
        binding.textStatus.setText(status.label());
        binding.textStatus.setTextColor(ContextCompat.getColor(context, OrderAdapter.statusColor(status)));
        binding.textCustomerName.setText(order.customerName());
        binding.textCustomerEmail.setText(order.customerEmail());
        binding.textCustomerLanguage.setVisibility(order.inEnglish() ? View.VISIBLE : View.GONE);
        binding.buttonEmail.setOnClickListener(button -> writeEmail(order));
        binding.textTotal.setText(Numbers.formatMoney(order.total()));

        binding.containerItems.removeAllViews();
        for (OrderDto.Item item : order.safeItems()) {
            binding.containerItems.addView(row(context,
                    getString(R.string.order_line, item.quantity(), item.productName()),
                    Numbers.formatMoney(item.lineTotal())));
            if (item.hasPersonalization()) {
                TextView text = text(context, getString(R.string.order_line_personalization, item.personalization()));
                text.setTextColor(ContextCompat.getColor(context, R.color.brand_orange));
                text.setTypeface(Typeface.DEFAULT_BOLD);
                text.setTextIsSelectable(true);
                binding.containerItems.addView(text);
            }
        }

        showRefundSummary(order);

        binding.containerHistory.removeAllViews();
        if (order.safeHistory().isEmpty()) {
            binding.containerHistory.addView(text(context, getString(R.string.order_no_history)));
        }
        for (OrderDto.StatusChange change : order.safeHistory()) {
            binding.containerHistory.addView(row(context,
                    change.newStatus().label() + " · " + change.changedBy(),
                    Dates.display(change.changedAt(), ZoneId.systemDefault())));
        }

        binding.containerActions.removeAllViews();
        if (status.allowedNext().isEmpty()) {
            binding.containerActions.addView(text(context, getString(R.string.order_no_actions)));
        }
        for (OrderStatus next : status.allowedNext()) {
            MaterialButton button = new MaterialButton(context);
            button.setText(next.label());
            button.setOnClickListener(clicked -> confirmAndChange(order, next));
            binding.containerActions.addView(button);
        }
    }

    private void showRefundSummary(OrderDto order) {
        FragmentOrderDetailBinding binding = binding();
        if (order.hasRefunds()) {
            binding.textRefundSummary.setText(getString(R.string.refund_done, Numbers.formatMoney(order.refundedAmount())));
        } else {
            binding.textRefundSummary.setText(order.canRefund() ? R.string.refund_none : R.string.refund_none_unpaid);
        }
        boolean refundable = role().canRefund() && order.canRefund();
        binding.buttonRefund.setVisibility(refundable ? View.VISIBLE : View.GONE);
        binding.buttonRefund.setOnClickListener(button -> RefundDialog.show(requireContext(),
                getString(R.string.refund_title, order.number()), order.refundable(),
                order.orderStatus().allowedNext().contains(OrderStatus.CANCELLED)
                        ? getString(R.string.refund_cancel_order) : null,
                viewModel::refund));
    }

    private void showRefunds(List<RefundDto> refunds) {
        Context context = requireContext();
        binding().containerRefunds.removeAllViews();
        for (RefundDto refund : refunds) {
            binding().containerRefunds.addView(row(context, getString(R.string.refund_line,
                    Dates.display(refund.createdAt(), ZoneId.systemDefault()),
                    getString(refund.online() ? R.string.refund_online : R.string.refund_manual),
                    refund.createdBy(), refund.reason()), "-" + Numbers.formatMoney(refund.amount())));
        }
    }

    /** Anulowanie zwraca towar na stan, więc prosi o potwierdzenie. */
    private void confirmAndChange(OrderDto order, OrderStatus next) {
        if (next != OrderStatus.CANCELLED) {
            viewModel.changeStatus(next);
            return;
        }
        Dialogs.confirm(requireContext(),
                getString(R.string.order_cancel_title, order.number()),
                getString(R.string.order_cancel_message),
                () -> viewModel.changeStatus(next));
    }

    private void writeEmail(OrderDto order) {
        Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(order.customerEmail())))
                .putExtra(Intent.EXTRA_SUBJECT, getString(order.inEnglish() ? R.string.order_email_subject_en
                        : R.string.order_email_subject, order.number()));
        try {
            startActivity(email);
        } catch (ActivityNotFoundException e) {
            showMessage(getString(R.string.order_email_unavailable));
        }
    }
}
