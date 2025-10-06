package com.sukesh.bt;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements AdapterView.OnItemClickListener
{
	private static final String TAG = "MainActivity";

	BluetoothAdapter mBluetoothAdapter;
	public ArrayList<BluetoothDevice> mBTDevices = new ArrayList<>();
	public DeviceListAdapter mDeviceListAdapter;
	ListView lvNewDevices;
	Button btnDiscover;

	// BroadcastReceiver for Bluetooth device discovery
	private final BroadcastReceiver mBroadcastReceiver3 = new BroadcastReceiver()
	{
		@Override
		public void onReceive (Context context, Intent intent)
		{
			final String action = intent.getAction();
			Log.d(TAG, "onReceive: ACTION FOUND.");
			if (BluetoothDevice.ACTION_FOUND.equals(action))
			{
				BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
				if (device != null)
				{
					mBTDevices.add(device);
					if (ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
					{
						return;
					}
					Log.d(TAG, "onReceive: " + device.getName() + ": " + device.getAddress());
					mDeviceListAdapter = new DeviceListAdapter(context, R.layout.bt_list_item, mBTDevices);
					lvNewDevices.setAdapter(mDeviceListAdapter);
				}
			}
		}
	};

	// Broadcast Receiver for pairing (bond state changes)
	private final BroadcastReceiver mBroadcastReceiver4 = new BroadcastReceiver()
	{
		@Override
		public void onReceive (Context context, Intent intent)
		{
			final String action = intent.getAction();
			if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action))
			{
				BluetoothDevice mDevice = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
				if (mDevice != null)
				{
					if (ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
					{
						return;
					}
					switch (mDevice.getBondState())
					{
						case BluetoothDevice.BOND_BONDED:
							Log.d(TAG, "BroadcastReceiver: BOND_BONDED.");
							break;
						case BluetoothDevice.BOND_BONDING:
							Log.d(TAG, "BroadcastReceiver: BOND_BONDING.");
							break;
						case BluetoothDevice.BOND_NONE:
							Log.d(TAG, "BroadcastReceiver: BOND_NONE.");
							break;
					}
				}
			}
		}
	};

	@Override
	protected void onDestroy ()
	{
		Log.d(TAG, "onDestroy: called.");
		super.onDestroy();
		unregisterReceiver(mBroadcastReceiver3);
		unregisterReceiver(mBroadcastReceiver4);
		if (mBluetoothAdapter != null && mBluetoothAdapter.isEnabled())
		{
			if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
			{
				return;
			}
			mBluetoothAdapter.disable();
		}
	}

	@Override
	protected void onCreate (Bundle savedInstanceState)
	{
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_main);
		lvNewDevices = findViewById(R.id.deviceList);
		btnDiscover = findViewById(R.id.btnDiscover);
		mBTDevices = new ArrayList<>();

		// Register for pairing state changes
		IntentFilter bondStateFilter = new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
		registerReceiver(mBroadcastReceiver4, bondStateFilter);

		mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
		lvNewDevices.setOnItemClickListener(MainActivity.this);

		// Automatically enable Bluetooth if disabled
		if (!mBluetoothAdapter.isEnabled())
		{
			Log.d(TAG, "onCreate: Enabling Bluetooth automatically.");
			Intent enableBTIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
			if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
			{
				return;
			}
			startActivityForResult(enableBTIntent, 1);
		}
		else
		{
			startBluetoothDiscovery();
		}

		btnDiscover.setOnClickListener(this::btnDiscover);
	}

	public void btnDiscover (View view)
	{
		Log.d(TAG, "btnDiscover: Looking for unpaired devices.");

		// Clear the list of previously discovered devices
		mBTDevices.clear();

		// Notify the adapter about the data change
		if (mDeviceListAdapter != null)
		{
			mDeviceListAdapter.notifyDataSetChanged();
		}

		// Check if Bluetooth is currently discovering, cancel it if true
		if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
		{
			return;
		}
		if (mBluetoothAdapter.isDiscovering())
		{
			mBluetoothAdapter.cancelDiscovery();
			Log.d(TAG, "btnDiscover: Canceling previous discovery.");
		}

		// Check Bluetooth permissions and start discovery
		checkBTPermissions();

		// Start a new discovery
		try
		{
			mBluetoothAdapter.startDiscovery();
			IntentFilter discoverDevicesIntent = new IntentFilter(BluetoothDevice.ACTION_FOUND);
			registerReceiver(mBroadcastReceiver3, discoverDevicesIntent);
		}
		catch (SecurityException e)
		{
			Log.e(TAG, "btnDiscover: SecurityException: " + e.getMessage());
		}
	}


	@Override
	protected void onActivityResult (int requestCode, int resultCode, Intent data)
	{
		if (requestCode == 1 && resultCode == RESULT_OK)
		{
			Log.d(TAG, "Bluetooth enabled. Starting discovery.");
			startBluetoothDiscovery();
		}
		super.onActivityResult(requestCode, resultCode, data);
	}

	private void startBluetoothDiscovery ()
	{
		Log.d(TAG, "startBluetoothDiscovery: Looking for unpaired devices.");
		// Check and request Bluetooth permissions
		checkBTPermissions();

		if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
		{
			return;
		}
		if (mBluetoothAdapter.isDiscovering())
		{
			mBluetoothAdapter.cancelDiscovery();
			Log.d(TAG, "startBluetoothDiscovery: Canceling previous discovery.");
		}

		try
		{
			mBluetoothAdapter.startDiscovery();
			IntentFilter discoverDevicesIntent = new IntentFilter(BluetoothDevice.ACTION_FOUND);
			registerReceiver(mBroadcastReceiver3, discoverDevicesIntent);
		}
		catch (SecurityException e)
		{
			Log.e(TAG, "startBluetoothDiscovery: SecurityException: " + e.getMessage());
		}
	}

	// Permissions for devices running API 23+ (Android 6.0)
	private void checkBTPermissions ()
	{
		int permissionCheck = this.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION);
		permissionCheck += this.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION);
		if (permissionCheck != 0)
		{
			this.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1001);
		}
	}

	@Override
	public void onItemClick (AdapterView<?> adapterView, View view, int i, long l)
	{
		if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
		{
			return;
		}
		mBluetoothAdapter.cancelDiscovery();
		BluetoothDevice device = mBTDevices.get(i);
		Log.d(TAG, "onItemClick: You Clicked on a device. " + device.getName() + " : " + device.getAddress());

		Log.d(TAG, "Trying to pair with " + device.getName());
		try
		{
			device.createBond();
		}
		catch (SecurityException e)
		{
			Log.e(TAG, "onItemClick: SecurityException: " + e.getMessage());
		}
	}
}
