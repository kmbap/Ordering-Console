#include <iostream>
#include <fstream>
#include <iomanip>
#include <sstream>
#include <string>
#include <vector>
#include <ctime>

using namespace std;

const string FILE_PATH = "data/transactions.csv";
const string HEADER = "txn_id,order_id,subtotal,vat,total,payment_method,reference_id,amount_paid,change,timestamp";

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

// Older transaction logs had a "discount" column. Remove it so every row matches HEADER.
void upgradeOldLog() {
    ifstream in(FILE_PATH);
    string header;
    if (!in.good() || !getline(in, header) || header == HEADER) {
        return;
    }

    vector<string> columns;
    stringstream headerStream(header);
    string column;
    int discountCol = -1;
    while (getline(headerStream, column, ',')) {
        if (column == "discount") {
            discountCol = (int) columns.size();
        }
        columns.push_back(column);
    }
    if (discountCol == -1) {
        return;
    }

    vector<string> rows;
    string line;
    while (getline(in, line)) {
        if (line.empty()) {
            continue;
        }
        stringstream rowStream(line);
        string field, rebuilt;
        int index = 0;
        while (getline(rowStream, field, ',')) {
            if (index != discountCol) {
                rebuilt += (rebuilt.empty() ? "" : ",") + field;
            }
            index++;
        }
        rows.push_back(rebuilt);
    }
    in.close();

    ofstream out(FILE_PATH, ios::trunc);
    out << HEADER << "\n";
    for (const string& row : rows) {
        out << row << "\n";
    }
}

int main(int argc, char* argv[]) {
    // args: order_id, subtotal, payment_method, amount_paid, [reference_id]
    if (argc < 5) {
        cout << "ERROR|Missing required POS arguments." << endl;
        return 1;
    }

    int orderId = 0;                                    // 1
    double subtotal = 0.0;                              // 100.00
    string paymentMethod = argv[3];                     // Cash, GCash, Maya
    double amountPaid = 0.0;                            // 150.00
    string referenceId = (argc >= 6) ? argv[5] : "N/A"; // 1234567890

    try {
        orderId = stoi(argv[1]);
        subtotal = stod(argv[2]);
        amountPaid = stod(argv[4]);
    } catch (...) {
        cout << "ERROR|Invalid numeric arguments." << endl;
        return 1;
    }

    if (subtotal < 0) {
        cout << "ERROR|Invalid subtotal." << endl;
        return 1;
    }

    double vatAmount = subtotal * 0.12;           // 12% VAT
    double finalTotal = subtotal + vatAmount;     // 112.00 (was 100.80 when a 10% discount was applied)
    double change = 0.0;                          // 38.00 (was 49.20)

    if (paymentMethod == "Cash") {
        if (amountPaid < finalTotal) {
            cout << "ERROR|Insufficient cash tendered." << endl;
            return 1;
        }
        change = amountPaid - finalTotal;
    } else if (paymentMethod == "GCash" || paymentMethod == "Bank Transfer" || paymentMethod == "Maya") {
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

    upgradeOldLog();
    bool writeHeader = isFileEmpty(FILE_PATH);

    ofstream file(FILE_PATH, ios::app);
    if (!file.is_open()) {
        cout << "ERROR|Could not open " << FILE_PATH << endl;
        return 1;
    }

    if (writeHeader) {
        file << HEADER << "\n";
    }

    string txnId = "TXN-" + to_string(time(0));
    string timestamp = getCurrentTimestamp();

    // Save to transactions.csv
    file << fixed << setprecision(2)
         << txnId << ","
         << orderId << ","
         << subtotal << ","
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
         << vatAmount << "|"
         << finalTotal << "|"
         << paymentMethod << "|"
         << referenceId << "|"
         << amountPaid << "|"
         << change << endl;

    return 0;
}