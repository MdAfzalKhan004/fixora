/**
 * Fixora – Isolated Phase 1 Preview Sample Data
 *
 * IMPORTANT:
 * This module supplies clearly labeled static preview data for Phase 1 UI/UX demonstration.
 * During Phase 3, each page will replace these reads with FixoraApi calls to /api/v1.
 */
(function (global) {
  "use strict";

  const STATUS_META = {
    SUBMITTED: { label: "Submitted", className: "status-submitted" },
    UNDER_REVIEW: { label: "Under Review", className: "status-under_review" },
    ASSIGNED: { label: "Assigned", className: "status-assigned" },
    IN_PROGRESS: { label: "In Progress", className: "status-in_progress" },
    RESOLVED: { label: "Resolved", className: "status-resolved" },
    CLOSED: { label: "Closed", className: "status-closed" },
    REOPENED: { label: "Reopened", className: "status-reopened" },
    REJECTED: { label: "Rejected", className: "status-rejected" }
  };

  const PRIORITY_META = {
    LOW: { label: "Low", className: "priority-low" },
    MEDIUM: { label: "Medium", className: "priority-medium" },
    HIGH: { label: "High", className: "priority-high" },
    URGENT: { label: "Urgent", className: "priority-urgent" }
  };

  const CATEGORIES = [
    {
      id: "CAT-01",
      name: "Road Damage",
      slug: "Road Damage",
      departmentId: "DEPT-01",
      departmentName: "Public Works & Roads",
      description: "Potholes, cracked asphalt, sunken manholes, and damaged pedestrian walkways.",
      active: true
    },
    {
      id: "CAT-02",
      name: "Water Supply",
      slug: "Water Supply",
      departmentId: "DEPT-02",
      departmentName: "Municipal Water Board",
      description: "Leaking distribution mains, low water pressure, and contaminated tap supply.",
      active: true
    },
    {
      id: "CAT-03",
      name: "Electricity Problems",
      slug: "Electricity Problems",
      departmentId: "DEPT-03",
      departmentName: "Power & Street Lighting",
      description: "Damaged junction boxes, exposed feeder lines, and localized grid outages.",
      active: true
    },
    {
      id: "CAT-04",
      name: "Waste Management",
      slug: "Waste Management",
      departmentId: "DEPT-04",
      departmentName: "Sanitation & Solid Waste",
      description: "Overflowing collection bins, missed curbside pickup, and illegal dumping.",
      active: true
    },
    {
      id: "CAT-05",
      name: "Street Lighting",
      slug: "Street Lighting",
      departmentId: "DEPT-03",
      departmentName: "Power & Street Lighting",
      description: "Non-functional street lamps, flickering poles, and dark pedestrian crossings.",
      active: true
    },
    {
      id: "CAT-06",
      name: "Drainage",
      slug: "Drainage",
      departmentId: "DEPT-05",
      departmentName: "Stormwater & Drainage",
      description: "Clogged storm drains, waterlogging after rainfall, and open sewer overflows.",
      active: true
    }
  ];

  const DEPARTMENTS = [
    {
      id: "DEPT-01",
      name: "Public Works & Roads",
      code: "PWR",
      leadEmail: "roads.dept@fixora.example",
      slaHours: 48,
      officerCount: 8,
      resolvedRate: 86
    },
    {
      id: "DEPT-02",
      name: "Municipal Water Board",
      code: "MWB",
      leadEmail: "water.dept@fixora.example",
      slaHours: 24,
      officerCount: 6,
      resolvedRate: 91
    },
    {
      id: "DEPT-03",
      name: "Power & Street Lighting",
      code: "PSL",
      leadEmail: "power.dept@fixora.example",
      slaHours: 24,
      officerCount: 7,
      resolvedRate: 89
    },
    {
      id: "DEPT-04",
      name: "Sanitation & Solid Waste",
      code: "SSW",
      leadEmail: "waste.dept@fixora.example",
      slaHours: 18,
      officerCount: 10,
      resolvedRate: 82
    },
    {
      id: "DEPT-05",
      name: "Stormwater & Drainage",
      code: "SWD",
      leadEmail: "drainage.dept@fixora.example",
      slaHours: 36,
      officerCount: 5,
      resolvedRate: 78
    }
  ];

  const OFFICERS = [
    {
      id: "OFF-101",
      name: "Arjun Nair",
      email: "arjun.nair@fixora.example",
      departmentId: "DEPT-01",
      departmentName: "Public Works & Roads",
      active: true,
      assignedCount: 6
    },
    {
      id: "OFF-102",
      name: "Meera Krishnan",
      email: "meera.krishnan@fixora.example",
      departmentId: "DEPT-02",
      departmentName: "Municipal Water Board",
      active: true,
      assignedCount: 4
    },
    {
      id: "OFF-103",
      name: "Rohan Deshmukh",
      email: "rohan.deshmukh@fixora.example",
      departmentId: "DEPT-03",
      departmentName: "Power & Street Lighting",
      active: true,
      assignedCount: 5
    },
    {
      id: "OFF-104",
      name: "Priya Menon",
      email: "priya.menon@fixora.example",
      departmentId: "DEPT-04",
      departmentName: "Sanitation & Solid Waste",
      active: true,
      assignedCount: 3
    },
    {
      id: "OFF-105",
      name: "Vikram Kulkarni",
      email: "vikram.kulkarni@fixora.example",
      departmentId: "DEPT-05",
      departmentName: "Stormwater & Drainage",
      active: false,
      assignedCount: 0
    }
  ];

  const SAMPLE_ISSUES = [
    {
      id: "FX-2026-0142",
      title: "Deep pothole near Central Market Bus Stop",
      description:
        "A wide asphalt depression has formed in the northbound lane just before the bus bay, causing sudden braking and water pooling during rain.",
      category: "Road Damage",
      area: "Ward 4 – Central Market",
      address: "184 Station Road, opposite Central Market Gate 2",
      landmark: "Central Market Bus Bay",
      lat: "12.9716",
      lng: "77.5946",
      submittedDate: "2026-12-10",
      assignedDate: "2026-12-11",
      status: "IN_PROGRESS",
      priority: "HIGH",
      aiSuggestedCategory: "Road Damage",
      aiSuggestedPriority: "HIGH",
      citizenName: "Ananya Sharma",
      departmentName: "Public Works & Roads",
      officerId: "OFF-101",
      officerName: "Arjun Nair",
      isPublic: true,
      image: "assets/images/sample-road.svg",
      adminRemarks: "Prioritized due to heavy morning commuter bus traffic.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-10 09:15", note: "Complaint submitted via Citizen Portal." },
        { status: "UNDER_REVIEW", date: "2026-12-10 11:40", note: "Verified location and public visibility." },
        { status: "ASSIGNED", date: "2026-12-11 08:50", note: "Assigned to Public Works & Roads (Arjun Nair)." },
        { status: "IN_PROGRESS", date: "2026-12-12 14:20", note: "Patching crew scheduled with hot-mix asphalt." }
      ]
    },
    {
      id: "FX-2026-0139",
      title: "Main water pipeline joint leak flooding sidewalk",
      description:
        "Continuous clean water leakage from a corroded valve chamber along Elm Avenue. Low pressure reported by nearby residential blocks.",
      category: "Water Supply",
      area: "Ward 7 – Green Park",
      address: "42 Elm Avenue, near Community Clinic",
      landmark: "Green Park Community Clinic",
      lat: "12.9784",
      lng: "77.6012",
      submittedDate: "2026-12-09",
      assignedDate: "2026-12-09",
      status: "RESOLVED",
      priority: "URGENT",
      aiSuggestedCategory: "Water Supply",
      aiSuggestedPriority: "URGENT",
      citizenName: "Karthik Rao",
      departmentName: "Municipal Water Board",
      officerId: "OFF-102",
      officerName: "Meera Krishnan",
      isPublic: true,
      image: "assets/images/sample-water.svg",
      adminRemarks: "Emergency valve replacement authorized.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-09 07:30", note: "Complaint logged by resident." },
        { status: "ASSIGNED", date: "2026-12-09 08:15", note: "Assigned to Municipal Water Board (Meera Krishnan)." },
        { status: "IN_PROGRESS", date: "2026-12-09 10:05", note: "Isolation valve shut and gasket replaced." },
        { status: "RESOLVED", date: "2026-12-10 16:45", note: "Pressure restored and site inspected clear." }
      ]
    },
    {
      id: "FX-2026-0145",
      title: "Three consecutive streetlights non-functional on Oak Bridge",
      description:
        "Poles #14, #15, and #16 along the pedestrian bridge remain dark after dusk, reducing visibility at the crosswalk.",
      category: "Street Lighting",
      area: "Ward 2 – Riverside",
      address: "Oak Bridge Approach Road, West Span",
      landmark: "Riverside Pedestrian Crosswalk",
      lat: "12.9652",
      lng: "77.5889",
      submittedDate: "2026-12-11",
      assignedDate: "2026-12-12",
      status: "ASSIGNED",
      priority: "HIGH",
      aiSuggestedCategory: "Street Lighting",
      aiSuggestedPriority: "HIGH",
      citizenName: "Ananya Sharma",
      departmentName: "Power & Street Lighting",
      officerId: "OFF-103",
      officerName: "Rohan Deshmukh",
      isPublic: true,
      image: "assets/images/sample-streetlight.svg",
      adminRemarks: "Check relay timer and underground feeder junction.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-11 19:40", note: "Evening outage reported with photo." },
        { status: "UNDER_REVIEW", date: "2026-12-12 09:10", note: "Reviewed by operations desk." },
        { status: "ASSIGNED", date: "2026-12-12 10:25", note: "Dispatched to Power & Street Lighting." }
      ]
    },
    {
      id: "FX-2026-0148",
      title: "Overflowing community waste container behind Civic Library",
      description:
        "Collection bin has not been cleared for two cycles, creating odor and scattered litter along the service lane.",
      category: "Waste Management",
      area: "Ward 5 – North District",
      address: "11 Library Service Lane",
      landmark: "North District Public Library",
      lat: "12.9821",
      lng: "77.5903",
      submittedDate: "2026-12-12",
      assignedDate: "",
      status: "UNDER_REVIEW",
      priority: "MEDIUM",
      aiSuggestedCategory: "Waste Management",
      aiSuggestedPriority: "MEDIUM",
      citizenName: "Farhan Ali",
      departmentName: "Sanitation & Solid Waste",
      officerId: "",
      officerName: "Pending Assignment",
      isPublic: true,
      image: "assets/images/sample-waste.svg",
      adminRemarks: "Scheduled for morning route verification.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-12 08:20", note: "Reported via Fixora web portal." },
        { status: "UNDER_REVIEW", date: "2026-12-12 11:00", note: "Awaiting route supervisor assignment." }
      ]
    },
    {
      id: "FX-2026-0151",
      title: "Blocked stormwater grate causing intersection pooling",
      description:
        "Silt and debris have blocked two corner drainage grates, leaving standing water across the pedestrian ramp.",
      category: "Drainage",
      area: "Ward 4 – Central Market",
      address: "90 Cross Street & Market Avenue",
      landmark: "Metro Station South Exit",
      lat: "12.9704",
      lng: "77.5968",
      submittedDate: "2026-12-13",
      assignedDate: "",
      status: "SUBMITTED",
      priority: "MEDIUM",
      aiSuggestedCategory: "Drainage",
      aiSuggestedPriority: "HIGH",
      citizenName: "Ananya Sharma",
      departmentName: "Stormwater & Drainage",
      officerId: "",
      officerName: "Pending Assignment",
      isPublic: true,
      image: "assets/images/sample-water.svg",
      adminRemarks: "",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-13 08:05", note: "Submitted by citizen; pending initial triage." }
      ]
    },
    {
      id: "FX-2026-0124",
      title: "Damaged feeder cabinet door on Parkview Lane",
      description:
        "Outer latch on roadside electrical distribution box is broken leaving internal panel exposed.",
      category: "Electricity Problems",
      area: "Ward 9 – Lakeview",
      address: "Parkview Lane, Block C",
      landmark: "Lakeview Primary School",
      lat: "12.9610",
      lng: "77.6104",
      submittedDate: "2026-12-03",
      assignedDate: "2026-12-03",
      status: "CLOSED",
      priority: "HIGH",
      aiSuggestedCategory: "Electricity Problems",
      aiSuggestedPriority: "URGENT",
      citizenName: "Neha Gupta",
      departmentName: "Power & Street Lighting",
      officerId: "OFF-103",
      officerName: "Rohan Deshmukh",
      isPublic: true,
      image: "assets/images/sample-streetlight.svg",
      adminRemarks: "Verified lock replacement and safety signage.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-03 10:15", note: "Safety hazard logged." },
        { status: "ASSIGNED", date: "2026-12-03 10:45", note: "Assigned to Rohan Deshmukh." },
        { status: "RESOLVED", date: "2026-12-04 15:30", note: "Cabinet door replaced and secured." },
        { status: "CLOSED", date: "2026-12-06 12:00", note: "Closed after citizen confirmation." }
      ]
    },
    {
      id: "FX-2026-0131",
      title: "Cracked curb and uneven paving stones outside Civic Hall",
      description:
        "Multiple loose paving tiles create a tripping hazard near the main entrance steps.",
      category: "Road Damage",
      area: "Ward 1 – Old Town",
      address: "5 Civic Plaza",
      landmark: "Municipal Civic Hall",
      lat: "12.9742",
      lng: "77.5811",
      submittedDate: "2026-12-06",
      assignedDate: "2026-12-07",
      status: "REOPENED",
      priority: "MEDIUM",
      aiSuggestedCategory: "Road Damage",
      aiSuggestedPriority: "MEDIUM",
      citizenName: "Ananya Sharma",
      departmentName: "Public Works & Roads",
      officerId: "OFF-101",
      officerName: "Arjun Nair",
      isPublic: true,
      image: "assets/images/sample-road.svg",
      adminRemarks: "Reopened for additional mortar leveling on east ramp.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-06 11:10", note: "Complaint submitted." },
        { status: "ASSIGNED", date: "2026-12-07 09:00", note: "Assigned to Arjun Nair." },
        { status: "RESOLVED", date: "2026-12-08 17:15", note: "Tiles reset." },
        { status: "REOPENED", date: "2026-12-11 10:30", note: "Reopened: corner slab still rocking." }
      ]
    },
    {
      id: "FX-2026-0118",
      title: "Duplicate report for private driveway resurfacing",
      description:
        "Request submitted for private residential driveway maintenance outside municipal road jurisdiction.",
      category: "Road Damage",
      area: "Ward 7 – Green Park",
      address: "Private Lane 3",
      landmark: "Willow Apartments",
      lat: "12.9799",
      lng: "77.6033",
      submittedDate: "2026-12-01",
      assignedDate: "",
      status: "REJECTED",
      priority: "LOW",
      aiSuggestedCategory: "Road Damage",
      aiSuggestedPriority: "LOW",
      citizenName: "Ananya Sharma",
      departmentName: "Public Works & Roads",
      officerId: "",
      officerName: "Unassigned",
      isPublic: false,
      image: "assets/images/sample-road.svg",
      adminRemarks: "Outside public municipal right-of-way.",
      timeline: [
        { status: "SUBMITTED", date: "2026-12-01 13:00", note: "Submitted by citizen." },
        { status: "UNDER_REVIEW", date: "2026-12-02 09:30", note: "Jurisdiction checked against city parcel map." },
        { status: "REJECTED", date: "2026-12-02 14:15", note: "Rejected: private property maintenance." }
      ]
    }
  ];

  const NOTIFICATIONS = {
    citizen: [
      {
        id: "N-C1",
        title: "Complaint FX-2026-0142 is now In Progress",
        message: "Public Works & Roads crew has scheduled hot-mix patching near Central Market Bus Stop.",
        time: "2 hours ago",
        unread: true
      },
      {
        id: "N-C2",
        title: "Officer assigned to FX-2026-0145",
        message: "Rohan Deshmukh (Power & Street Lighting) has been assigned to the Oak Bridge streetlight outage.",
        time: "Yesterday, 10:25 AM",
        unread: true
      },
      {
        id: "N-C3",
        title: "Complaint FX-2026-0131 reopened",
        message: "Your reopen request for Civic Hall paving stones is back with Public Works & Roads.",
        time: "2 days ago",
        unread: false
      }
    ],
    admin: [
      {
        id: "N-A1",
        title: "New complaint awaiting triage: FX-2026-0151",
        message: "Blocked stormwater grate reported in Ward 4 – Central Market.",
        time: "35 mins ago",
        unread: true
      },
      {
        id: "N-A2",
        title: "Reopened complaint requires review",
        message: "FX-2026-0131 was reopened by citizen after initial resolution.",
        time: "1 day ago",
        unread: true
      },
      {
        id: "N-A3",
        title: "Department SLA milestone reached",
        message: "Municipal Water Board resolved urgent issue FX-2026-0139 within 24 hours.",
        time: "3 days ago",
        unread: false
      }
    ],
    officer: [
      {
        id: "N-O1",
        title: "New assignment: FX-2026-0145",
        message: "Three consecutive streetlights non-functional on Oak Bridge (High priority).",
        time: "1 hour ago",
        unread: true
      },
      {
        id: "N-O2",
        title: "Reopened task assigned: FX-2026-0131",
        message: "Admin added remark: Check corner slab leveling on east ramp.",
        time: "Yesterday, 11:00 AM",
        unread: true
      },
      {
        id: "N-O3",
        title: "Complaint FX-2026-0124 closed",
        message: "Citizen confirmed feeder cabinet repair on Parkview Lane.",
        time: "4 days ago",
        unread: false
      }
    ]
  };

  global.FixoraPreviewData = {
    PREVIEW_NOTICE: "Phase 1 Sample Preview Data – Live database values load in Phase 3.",
    STATUS_META,
    PRIORITY_META,
    CATEGORIES,
    DEPARTMENTS,
    OFFICERS,
    SAMPLE_ISSUES,
    NOTIFICATIONS
  };
})(window);
