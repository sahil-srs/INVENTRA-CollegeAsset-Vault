// ============================================================================
// Inventra CollegeAsset-Vault  -  DS module (Data Structures using C++)
// Console version of the maintenance engine. The Java dashboard uses the same
// ideas and the same sample data.
//   CO1: 2D array      -> PC lab seating
//   CO2: linked list   -> complaint and repair history
//   CO3: queue, stack  -> circular dispatch queue, undo stack
//   CO4: search, sort  -> linear search, QuickSort (highest priority first)
// Build: g++ -std=c++11 -Wall ds/ds_module.cpp -o ds/ds_module
// ============================================================================
#include <iostream>
#include <iomanip>
#include <string>
#include <limits>
#include <cstdlib>
using namespace std;

const int ROWS = 3, COLS = 4, TOTAL = ROWS * COLS;
const int MAX = 100;          // maximum complaints and undo steps
const int QCAP = MAX + 1;     // a circular queue needs one spare slot

enum Status { WORKING = 0, FAULTY = 1, INSPECTION = 2 };            // same codes as the Java and OpenGL modules
enum TicketState { PENDING, DISPATCHED, RESOLVED, CANCELLED };

const char* STATUS_NAME[] = {"Working", "Faulty", "Inspection"};
const char* PRIORITY_NAME[] = {"", "High", "Medium", "Low"};
const char* FAULT_NAME[] = {"", "Mouse", "Keyboard", "Display", "Network", "Other"};   // same fault codes as the COA module
const char* STATE_NAME[] = {"Pending", "Dispatched", "Resolved", "Cancelled"};

// CO1: 2D array. Same sample data as the Java app and the 3D lab (PC3, PC9 faulty, PC8 inspection).
int pcStatus[ROWS][COLS] = {
    {0, 0, 1, 0},
    {0, 0, 0, 2},
    {1, 0, 0, 0}
};

// CO2: singly linked list of complaints
struct Complaint {
    int id, pcID, faultType, priority;
    string problem;
    TicketState state;
    Complaint* next;
};

Complaint *head = nullptr, *tail = nullptr;
int nextID = 1001, complaintCount = 0;

// CO3: stack for undo
struct Action {
    int pcID, oldStatus;
    Complaint* complaint;       // complaint touched by the action (may be null)
    bool created;               // true if the action created the complaint
    TicketState oldState;
    string label;
};

Action undoStack[MAX];
int top = -1;

// CO3: circular queue of complaint ids waiting for dispatch
int dispatchQueue[QCAP];
int front = 0, qsize = 0;

int getStatus(int pcID) { return pcStatus[(pcID - 1) / COLS][(pcID - 1) % COLS]; }
void setStatus(int pcID, int s) { pcStatus[(pcID - 1) / COLS][(pcID - 1) % COLS] = s; }

bool enqueue(int id) {
    if (qsize == QCAP) return false;
    dispatchQueue[(front + qsize) % QCAP] = id;
    qsize++;
    return true;
}

int dequeue() {
    if (qsize == 0) return -1;
    int id = dispatchQueue[front];
    front = (front + 1) % QCAP;
    qsize--;
    return id;
}

void clearQueue() { front = 0; qsize = 0; }

// CO4: linear search
Complaint* findComplaint(int id) {
    for (Complaint* t = head; t != nullptr; t = t->next)
        if (t->id == id) return t;
    return nullptr;
}

// Highest priority first; older complaint first when priorities are equal
bool before(Complaint* a, Complaint* b) {
    if (a->priority != b->priority) return a->priority < b->priority;
    return a->id < b->id;
}

// CO4: QuickSort
void quickSort(Complaint* a[], int low, int high) {
    if (low >= high) return;
    int i = low, j = high;
    Complaint* pivot = a[(low + high) / 2];

    while (i <= j) {
        while (before(a[i], pivot)) i++;
        while (before(pivot, a[j])) j--;
        if (i <= j) {
            Complaint* tmp = a[i]; a[i] = a[j]; a[j] = tmp;
            i++; j--;
        }
    }
    if (low < j) quickSort(a, low, j);
    if (i < high) quickSort(a, i, high);
}

int getPending(Complaint* a[]) {
    int n = 0;
    for (Complaint* t = head; t != nullptr; t = t->next)
        if (t->state == PENDING) a[n++] = t;
    return n;
}

// The queue always holds the pending complaints in priority order.
void rebuildQueue() {
    Complaint* a[MAX];
    int n = getPending(a);
    quickSort(a, 0, n - 1);
    clearQueue();
    for (int i = 0; i < n; i++) enqueue(a[i]->id);
}

// A PC status follows its open complaints: pending = faulty, dispatched = inspection.
void syncPC(int pcID) {
    bool pending = false, dispatched = false;
    for (Complaint* t = head; t != nullptr; t = t->next) {
        if (t->pcID != pcID) continue;
        if (t->state == PENDING) pending = true;
        if (t->state == DISPATCHED) dispatched = true;
    }
    setStatus(pcID, pending ? FAULTY : (dispatched ? INSPECTION : WORKING));
}

void pushAction(const Action& a) {
    if (top == MAX - 1) {                       // drop the oldest step instead of blocking new work
        for (int i = 1; i < MAX; i++) undoStack[i - 1] = undoStack[i];
        top--;
    }
    undoStack[++top] = a;
}

Action makeAction(int pcID, Complaint* c, bool created, const string& label) {
    Action a;
    a.pcID = pcID;
    a.oldStatus = getStatus(pcID);
    a.complaint = c;
    a.created = created;
    a.oldState = c ? c->state : PENDING;
    a.label = label;
    return a;
}

// ---------------------------------------------------------------- input helpers

int readInt(const string& prompt, int low, int high) {
    int value;
    while (true) {
        cout << prompt;
        if (cin >> value && value >= low && value <= high) {
            cin.ignore(numeric_limits<streamsize>::max(), '\n');
            return value;
        }
        if (cin.eof()) exit(0);
        cin.clear();
        cin.ignore(numeric_limits<streamsize>::max(), '\n');
        cout << "Please enter a number from " << low << " to " << high << ".\n";
    }
}

// ---------------------------------------------------------------- features

// CO1: display the 2D array
void displayLab() {
    cout << "\n===== PC LAB SEATING =====\n";
    for (int i = 0; i < ROWS; i++) {
        for (int j = 0; j < COLS; j++) {
            int id = i * COLS + j + 1;
            cout << left << setw(6) << ("PC" + to_string(id))
                 << setw(14) << (string("[") + STATUS_NAME[pcStatus[i][j]] + "]");
        }
        cout << "\n";
    }
}

// Manual status change (can be undone)
void updatePC() {
    int id = readInt("Enter PC ID (1-12): ", 1, TOTAL);
    cout << "0. Working\n1. Faulty\n2. Inspection\n";
    int status = readInt("Enter new status: ", 0, 2);

    if (getStatus(id) == status) {
        cout << "Status is already the same.\n";
        return;
    }
    pushAction(makeAction(id, nullptr, false, "status change of PC" + to_string(id)));
    setStatus(id, status);
    cout << "PC status updated successfully.\n";
}

void addComplaint() {
    if (complaintCount == MAX) {
        cout << "Complaint limit reached.\n";
        return;
    }
    int pcID = readInt("Enter PC ID (1-12): ", 1, TOTAL);
    cout << "Fault type (1=Mouse, 2=Keyboard, 3=Display, 4=Network, 5=Other)\n";
    int fault = readInt("Enter fault type: ", 1, 5);

    for (Complaint* t = head; t != nullptr; t = t->next) {
        if (t->pcID == pcID && t->faultType == fault && (t->state == PENDING || t->state == DISPATCHED)) {
            cout << "A " << FAULT_NAME[fault] << " fault is already open for PC" << pcID
                 << " (complaint " << t->id << ").\n";
            return;
        }
    }

    cout << "Problem details (press Enter to skip): ";
    string problem;
    getline(cin, problem);
    if (problem.empty()) problem = string(FAULT_NAME[fault]) + " fault";

    int priority = readInt("Priority (1=High, 2=Medium, 3=Low): ", 1, 3);

    Complaint* node = new Complaint{nextID, pcID, fault, priority, problem, PENDING, nullptr};
    Action action = makeAction(pcID, node, true, "complaint on PC" + to_string(pcID));

    if (head == nullptr) head = tail = node;
    else { tail->next = node; tail = node; }
    complaintCount++;
    nextID++;

    pushAction(action);
    syncPC(pcID);
    rebuildQueue();

    cout << "Complaint added successfully!\nComplaint ID: " << node->id << "\nPC marked as Faulty.\n";
}

void printComplaintLine(Complaint* t) {
    cout << "Complaint " << t->id << " | PC" << t->pcID << " | " << FAULT_NAME[t->faultType]
         << " | Priority: " << PRIORITY_NAME[t->priority] << " | " << STATE_NAME[t->state]
         << " | " << t->problem << "\n";
}

// CO2: traverse the linked list
void displayComplaints() {
    if (head == nullptr) {
        cout << "No complaints available.\n";
        return;
    }
    cout << "\n===== MAINTENANCE COMPLAINTS AND HISTORY =====\n";
    for (Complaint* t = head; t != nullptr; t = t->next) printComplaintLine(t);
}

void searchComplaint() {
    int id = readInt("Enter Complaint ID: ", 1, 999999);
    Complaint* t = findComplaint(id);
    if (t == nullptr) {
        cout << "Complaint not found.\n";
        return;
    }
    cout << "\nComplaint Found!\n";
    printComplaintLine(t);
}

void sortComplaints() {
    Complaint* a[MAX];
    int n = getPending(a);
    if (n == 0) {
        cout << "No pending complaints.\n";
        return;
    }
    quickSort(a, 0, n - 1);
    cout << "\n===== PRIORITY-WISE PENDING COMPLAINTS =====\n";
    for (int i = 0; i < n; i++) printComplaintLine(a[i]);
}

void dispatchNext() {
    while (qsize > 0) {
        Complaint* c = findComplaint(dequeue());
        if (c == nullptr || c->state != PENDING) continue;

        pushAction(makeAction(c->pcID, c, false, "dispatch of complaint " + to_string(c->id)));
        c->state = DISPATCHED;
        syncPC(c->pcID);
        rebuildQueue();

        cout << "\nComplaint dispatched successfully!\n";
        printComplaintLine(c);
        cout << "PC marked as Under Inspection.\n";
        return;
    }
    cout << "No pending complaints in the queue.\n";
}

void resolveComplaint() {
    int id = readInt("Enter Complaint ID to resolve: ", 1, 999999);
    Complaint* c = findComplaint(id);
    if (c == nullptr) {
        cout << "Complaint not found.\n";
        return;
    }
    if (c->state == RESOLVED || c->state == CANCELLED) {
        cout << "Complaint is already " << STATE_NAME[c->state] << ".\n";
        return;
    }
    pushAction(makeAction(c->pcID, c, false, "resolve of complaint " + to_string(c->id)));
    c->state = RESOLVED;
    syncPC(c->pcID);
    rebuildQueue();
    cout << "Complaint resolved successfully.\nRepair history has been retained.\n";
}

// CO3: undo any change, including complaint changes
void undoAction() {
    if (top == -1) {
        cout << "No action available to undo.\n";
        return;
    }
    Action a = undoStack[top--];
    if (a.complaint != nullptr)
        a.complaint->state = a.created ? CANCELLED : a.oldState;
    setStatus(a.pcID, a.oldStatus);
    rebuildQueue();
    cout << "Undone: " << a.label << ".\n";
}

void clearComplaints() {
    while (head != nullptr) {
        Complaint* t = head;
        head = head->next;
        delete t;
    }
    tail = nullptr;
}

// Same sample complaints as the Java app
void addSample(int pcID, int fault, int priority, const string& problem, TicketState state) {
    Complaint* node = new Complaint{nextID++, pcID, fault, priority, problem, state, nullptr};
    if (head == nullptr) head = tail = node;
    else { tail->next = node; tail = node; }
    complaintCount++;
}

int main() {
    addSample(3, 1, 2, "Mouse not working", PENDING);
    addSample(8, 2, 2, "Keyboard keys not responding", DISPATCHED);
    addSample(9, 3, 1, "Display flickering", PENDING);
    rebuildQueue();

    int choice = 0;
    do {
        cout << "\n\n===== INVENTRA COLLEGEASSET-VAULT (DS MODULE) =====\n"
             << " 1. Display PC Lab Seating\n"
             << " 2. Update PC Status\n"
             << " 3. Add Maintenance Complaint\n"
             << " 4. Display Complaints / History\n"
             << " 5. Search Complaint (Linear Search)\n"
             << " 6. Resolve Complaint\n"
             << " 7. Dispatch Next Complaint (Queue)\n"
             << " 8. Display Priority-Wise Complaints (QuickSort)\n"
             << " 9. Undo Last Change (Stack)\n"
             << "10. Exit\n";
        choice = readInt("Enter choice: ", 1, 10);

        switch (choice) {
            case 1: displayLab(); break;
            case 2: updatePC(); break;
            case 3: addComplaint(); break;
            case 4: displayComplaints(); break;
            case 5: searchComplaint(); break;
            case 6: resolveComplaint(); break;
            case 7: dispatchNext(); break;
            case 8: sortComplaints(); break;
            case 9: undoAction(); break;
            case 10:
                clearComplaints();
                cout << "CollegeAsset-Vault DS module closed.\n";
                break;
        }
    } while (choice != 10);

    return 0;
}
