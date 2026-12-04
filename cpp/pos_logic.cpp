#include <iostream>
#include <fstream>
#include <iomanip>
#include <string>
#include <ctime>

using namespace std;

string getCurrentTimestamp() {
    time_t now = time(0);
    tm *ltm = localtime(&now);
    char buffer[20];
    strftime(buffer, sizeof(buffer), "%Y-%m-%d %H:%M:%S", ltm);
    return string(buffer);
}

bool isFileEmpty(const string& filename) {
    ifstream file(filename);
    return !file.good() || file.peek() == ifstream::traits_type::eof();
}

int main(int argc, char* argv[]) {
    // args: order_id, subtotal, discount_rate, payment_method, amount_paid, [reference_id]
    if (argc < 6) {
        cout << "ERROR|Missing required POS arguments." << endl;
        return 1;
    }

    int orderId = 0;                                    // 1
    double subtotal = 0.0;                              // 100.00
    double discountRate = 0.0;                          // 0.10
    string paymentMethod = argv[4];                     // Cash, GCash, Maya
    double amountPaid = 0.0;                            // 150.00
    string referenceId = (argc >= 7) ? argv[6] : "N/A"; // 1234567890

    try {
        orderId = stoi(argv[1]);
        subtotal = stod(argv[2]);
        discountRate = stod(argv[3]);
        amountPaid = stod(argv[5]);
    } catch (...) {
        cout << "ERROR|Invalid numeric arguments." << endl;
        return 1;
    }

    if (subtotal < 0 || discountRate < 0 || discountRate > 1) {
        cout << "ERROR|Invalid subtotal or discount rate." << endl;
        return 1;
    }

    double discountAmount = subtotal * discountRate;       // 10.00
    double discountedSubtotal = subtotal - discountAmount; // 90.00
    double vatAmount = discountedSubtotal * 0.12;          // 12% VAT
    double finalTotal = discountedSubtotal + vatAmount;    // 100.80
    double change = 0.0;                                   // 49.20

    if (paymentMethod == "Cash") {
        if (amountPaid < finalTotal) {
            cout << "ERROR|Insufficient cash tendered." << endl;
            return 1;
        }
        change = amountPaid - finalTotal;
    } else if (paymentMethod == "GCash" || paymentMethod == "Maya" || paymentMethod == "Bank Transfer") {
        if (referenceId == "N/A" || referenceId.empty()) {
            cout << "ERROR|Reference ID required for " << paymentMethod << "." << endl;
            return 1;
        }
        amountPaid = finalTotal;
        change = 0.0;
    } else {
        cout << "ERROR|Unsupported payment method. Use Cash, GCash, or Bank Transfer." << endl;
        return 1;
    }

    const string filePath = "data/transactions.csv";
    bool writeHeader = isFileEmpty(filePath);

    ofstream file(filePath, ios::app);
    if (!file.is_open()) {
        cout << "ERROR|Could not open data/transactions.csv" << endl;
        return 1;
    }

    if (writeHeader) {
        file << "txn_id,order_id,subtotal,discount,vat,total,payment_method,reference_id,amount_paid,change,timestamp\n";
    }

    string txnId = "TXN-" + to_string(time(0));
    string timestamp = getCurrentTimestamp();

    // Save to transactions.csv
    file << fixed << setprecision(2)
         << txnId << ","
         << orderId << ","
         << subtotal << ","
         << discountAmount << ","
         << vatAmount << ","
         << finalTotal << ","
         << paymentMethod << ","
         << referenceId << ","
         << amountPaid << ","
         << change << ","
         << timestamp << "\n";
    file.close();

    // Output for Python receipt
    cout << fixed << setprecision(2)
         << "SUCCESS|" << txnId << "|"
         << orderId << "|"
         << subtotal << "|"
         << discountAmount << "|"
         << vatAmount << "|"
         << finalTotal << "|"
         << paymentMethod << "|"
         << referenceId << "|"
         << amountPaid << "|"
         << change << endl;

    return 0;
}
